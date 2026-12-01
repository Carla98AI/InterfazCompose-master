package com.example.interfazcompose.data.repository

import com.example.interfazcompose.data.local.RoomDao
import com.example.interfazcompose.data.local.RoomEntity
import com.example.interfazcompose.data.local.RoomUsageEntity
import com.example.interfazcompose.data.remote.FittingRoomApi
import com.example.interfazcompose.data.remote.OccupancyRequest
import com.example.interfazcompose.data.remote.RoomDto
import com.example.interfazcompose.data.remote.RoomNameRequest
import com.example.interfazcompose.data.remote.UsageDto
import com.example.interfazcompose.data.remote.UsageRequest
import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.model.RoomStatus
import com.example.interfazcompose.domain.validation.UsageTime
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// PRUEBAS UNITARIAS del Repository.
// MockK reemplaza al DAO de Room y a la API de Retrofit, así las pruebas
// corren en la JVM sin emulador, sin base de datos y sin servidor.
class FittingRoomRepositoryTest {

    private val now = 1_700_000_000_000L

    private lateinit var dao: RoomDao
    private lateinit var api: FittingRoomApi
    private lateinit var repository: FittingRoomRepository

    private val room = FittingRoom(1, "Probador 01", RoomStatus.AVAILABLE)
    private val roomDto = RoomDto(1, "Probador 01", "AVAILABLE", null, 0, "", false)
    private val openUsage = RoomUsageEntity(
        id = 7L, roomId = 1, entryTime = 1_000L, exitTime = null,
        itemCount = 3, category = "Vestuario"
    )

    @Before
    fun setUp() {
        dao = mockk(relaxUnitFun = true)
        api = mockk(relaxUnitFun = true)

        every { dao.observeAll() } returns flowOf(emptyList())
        coEvery { dao.getAll() } returns emptyList()
        coEvery { dao.getRoom(any()) } returns null

        // Toda operación termina con refresh(): estas son sus respuestas base.
        coEvery { api.getRooms() } returns listOf(roomDto)
        coEvery { api.getHistory() } returns emptyList()

        repository = FittingRoomRepository(dao, api) { now }
    }

    // ERROR HTTP con el JSON que entrega el GlobalExceptionHandler del backend.
    private fun httpError(code: Int, body: String): HttpException =
        HttpException(
            Response.error<Any>(code, body.toResponseBody("application/json".toMediaType()))
        )

    // Ejecuta el bloque y devuelve la excepción esperada.
    private suspend inline fun <reified E : Throwable> failsWith(block: () -> Unit): E {
        try {
            block()
        } catch (error: Throwable) {
            if (error is E) return error
            throw error
        }
        fail("Se esperaba ${E::class.simpleName}")
        throw IllegalStateException()
    }

    // ---------- LECTURA Y SINCRONIZACIÓN ----------

    @Test
    fun `rooms convierte las filas de Room al modelo de dominio`() = runTest {
        every { dao.observeAll() } returns flowOf(
            listOf(RoomEntity(2, "Probador 02", "OCCUPIED", 500L, 4, "Calzado", true))
        )
        repository = FittingRoomRepository(dao, api) { now }

        val rooms = repository.rooms.first()

        assertEquals(1, rooms.size)
        assertEquals(RoomStatus.OCCUPIED, rooms[0].status)
        assertEquals(4, rooms[0].itemCount)
        assertTrue(rooms[0].alertSent)
    }

    @Test
    fun `refresh copia en Room los datos del servidor y conserva las fotos locales`() = runTest {
        coEvery { api.getRooms() } returns listOf(
            RoomDto(1, "Probador 01", "OCCUPIED", 500L, 2, "Calzado", false),
            RoomDto(2, "Probador 02", "ESTADO_DESCONOCIDO", null, 0, null, false)
        )
        coEvery { api.getHistory() } returns listOf(
            UsageDto(7L, 1, 500L, null, 2, "Calzado", false),
            UsageDto(8L, 2, 100L, 200L, 5, null, true)
        )
        coEvery { dao.getAll() } returns listOf(
            RoomEntity(
                1, "Probador 01", "AVAILABLE", null, 0, "", false,
                occupancyPhotoPath = "/fotos/ocupacion.jpg",
                cleaningPhotoPath = "/fotos/limpieza.jpg"
            )
        )
        val savedRooms = slot<List<RoomEntity>>()
        val savedUsages = slot<List<RoomUsageEntity>>()
        coEvery { dao.saveAll(capture(savedRooms)) } returns Unit
        coEvery { dao.saveUsages(capture(savedUsages)) } returns Unit

        repository.refresh()

        assertEquals("OCCUPIED", savedRooms.captured[0].status)
        assertEquals("/fotos/ocupacion.jpg", savedRooms.captured[0].occupancyPhotoPath)
        assertEquals("/fotos/limpieza.jpg", savedRooms.captured[0].cleaningPhotoPath)
        // Un estado que la app no conoce se trata como disponible.
        assertEquals("AVAILABLE", savedRooms.captured[1].status)
        assertEquals("", savedRooms.captured[1].category)
        assertNull(savedRooms.captured[1].occupancyPhotoPath)
        coVerify { dao.deleteRoomsNotIn(listOf(1, 2)) }

        assertEquals(listOf(7L, 8L), savedUsages.captured.map { it.id })
        assertNull(savedUsages.captured[0].exitTime)
        assertEquals("", savedUsages.captured[1].category)
        assertTrue(savedUsages.captured[1].wasEdited)
        coVerify { dao.deleteUsagesNotIn(listOf(7L, 8L)) }
    }

    @Test
    fun `refresh vacia las tablas cuando el servidor no tiene datos`() = runTest {
        coEvery { api.getRooms() } returns emptyList()
        coEvery { api.getHistory() } returns emptyList()

        repository.refresh()

        coVerify { dao.deleteAllRooms() }
        coVerify { dao.deleteAllUsages() }
        coVerify(exactly = 0) { dao.saveAll(any()) }
        coVerify(exactly = 0) { dao.saveUsages(any()) }
    }

    // ---------- ERRORES DE RED ----------

    @Test
    fun `sin conexion se informa con un mensaje claro y no se toca Room`() = runTest {
        coEvery { api.getRooms() } throws IOException("timeout")

        val error = failsWith<RepositoryException> { repository.refresh() }

        assertEquals(FittingRoomRepository.OFFLINE_MESSAGE, error.message)
        assertTrue(error.isOffline())
        coVerify(exactly = 0) { dao.saveAll(any()) }
    }

    @Test
    fun `un error del servidor muestra el mensaje que envia el backend`() = runTest {
        coEvery { api.deleteRoom(1) } throws
            httpError(409, """{"status":409,"message":"No se puede eliminar un probador ocupado"}""")

        val error = failsWith<RepositoryException> { repository.deleteRoom(1) }

        assertEquals("No se puede eliminar un probador ocupado", error.message)
        assertFalse(error.isOffline())
    }

    @Test
    fun `un error del servidor sin mensaje usa un texto con el codigo`() = runTest {
        coEvery { api.deleteRoom(1) } throws httpError(500, "no es json")

        val error = failsWith<RepositoryException> { repository.deleteRoom(1) }

        assertEquals("El servidor rechazó la operación (código 500).", error.message)
    }

    @Test
    fun `isOffline es falso para errores que no son de red`() {
        assertFalse(IllegalStateException("otro").isOffline())
        assertFalse(RepositoryException("sin causa").isOffline())
    }

    // ---------- PROBADORES: CRUD ----------

    @Test
    fun `createRoom envia el nombre limpio y refresca`() = runTest {
        coEvery { api.createRoom(any()) } returns roomDto

        repository.createRoom("  Probador 09  ")

        coVerify { api.createRoom(RoomNameRequest("Probador 09")) }
        coVerify { api.getRooms() }
    }

    @Test
    fun `createRoom rechaza un nombre vacio o demasiado largo sin llamar al servidor`() = runTest {
        failsWith<IllegalArgumentException> { repository.createRoom("   ") }
        failsWith<IllegalArgumentException> { repository.createRoom("x".repeat(41)) }

        coVerify(exactly = 0) { api.createRoom(any()) }
    }

    @Test
    fun `renameRoom actualiza el nombre en el servidor`() = runTest {
        coEvery { api.renameRoom(any(), any()) } returns roomDto

        repository.renameRoom(1, " Probador VIP ")

        coVerify { api.renameRoom(1, RoomNameRequest("Probador VIP")) }
    }

    @Test
    fun `deleteRoom elimina en el servidor y refresca`() = runTest {
        repository.deleteRoom(1)

        coVerify { api.deleteRoom(1) }
        coVerify { api.getRooms() }
    }

    // ---------- PROBADORES: cambios de estado ----------

    @Test
    fun `assign ocupa el probador con la hora actual y guarda la foto`() = runTest {
        coEvery { api.occupy(any(), any()) } returns roomDto
        val stored = RoomEntity(
            1, "Probador 01", "OCCUPIED", now, 3, "Vestuario", false,
            cleaningPhotoPath = "/fotos/vieja.jpg"
        )
        coEvery { dao.getRoom(1) } returns stored

        repository.assign(room, 3, " Vestuario ", "/fotos/nueva.jpg")

        coVerify { api.occupy(1, OccupancyRequest(3, "Vestuario", now)) }
        coVerify {
            dao.save(stored.copy(occupancyPhotoPath = "/fotos/nueva.jpg", cleaningPhotoPath = null))
        }
    }

    @Test
    fun `assign rechaza cantidades fuera de rango y categoria vacia`() = runTest {
        failsWith<IllegalArgumentException> { repository.assign(room, 0, "Vestuario") }
        failsWith<IllegalArgumentException> { repository.assign(room, 13, "Vestuario") }
        failsWith<IllegalArgumentException> { repository.assign(room, 3, "  ") }

        coVerify(exactly = 0) { api.occupy(any(), any()) }
    }

    @Test
    fun `assign no falla si el probador ya no esta en Room despues de refrescar`() = runTest {
        coEvery { api.occupy(any(), any()) } returns roomDto

        repository.assign(room, 3, "Vestuario")

        coVerify(exactly = 0) { dao.save(any()) }
    }

    @Test
    fun `editItemCount corrige las prendas del uso abierto`() = runTest {
        coEvery { dao.getActiveUsage(1) } returns openUsage
        coEvery { api.updateUsage(any(), any()) } returns
            UsageDto(7L, 1, 1_000L, null, 5, "Vestuario", true)

        repository.editItemCount(1, 5)

        coVerify {
            api.updateUsage(7L, UsageRequest(1, 1_000L, null, 5, "Vestuario"))
        }
    }

    @Test
    fun `editItemCount falla si no hay un uso abierto o la cantidad es invalida`() = runTest {
        coEvery { dao.getActiveUsage(1) } returns null

        val error = failsWith<RepositoryException> { repository.editItemCount(1, 5) }
        assertEquals("No existe una atención activa en este probador.", error.message)

        failsWith<IllegalArgumentException> { repository.editItemCount(1, 0) }
        coVerify(exactly = 0) { api.updateUsage(any(), any()) }
    }

    @Test
    fun `release y finishCleaning llaman a su ruta y refrescan`() = runTest {
        coEvery { api.release(1) } returns roomDto
        coEvery { api.finishCleaning(1) } returns roomDto

        repository.release(room)
        repository.finishCleaning(room)

        coVerify { api.release(1) }
        coVerify { api.finishCleaning(1) }
        coVerify(exactly = 2) { api.getRooms() }
    }

    @Test
    fun `markAlertSent marca la alerta en el servidor y en Room`() = runTest {
        val stored = RoomEntity(1, "Probador 01", "OCCUPIED", 500L, 3, "Vestuario", false)
        coEvery { api.markAlert(1) } returns roomDto
        coEvery { dao.getRoom(1) } returns stored

        repository.markAlertSent(room)

        coVerify { api.markAlert(1) }
        coVerify { dao.save(stored.copy(alertSent = true)) }
    }

    @Test
    fun `markAlertSent marca la alerta localmente aunque el servidor no responda`() = runTest {
        val stored = RoomEntity(1, "Probador 01", "OCCUPIED", 500L, 3, "Vestuario", false)
        coEvery { api.markAlert(1) } throws IOException("sin red")
        coEvery { dao.getRoom(1) } returns stored

        repository.markAlertSent(room)

        coVerify { dao.save(stored.copy(alertSent = true)) }
    }

    @Test
    fun `markAlertSent no guarda nada si el probador no existe en Room`() = runTest {
        coEvery { api.markAlert(1) } returns roomDto

        repository.markAlertSent(room)

        coVerify(exactly = 0) { dao.save(any()) }
    }

    // ---------- HISTORIAL: CRUD ----------

    @Test
    fun `addUsage agrega un uso terminado`() = runTest {
        coEvery { api.createUsage(any()) } returns
            UsageDto(9L, 1, 1_000L, 5_000L, 4, "Calzado", false)

        repository.addUsage(1, 1_000L, 5_000L, 4, " Calzado ")

        coVerify { api.createUsage(UsageRequest(1, 1_000L, 5_000L, 4, "Calzado")) }
        coVerify { api.getHistory() }
    }

    @Test
    fun `updateUsage corrige un registro que ya termino`() = runTest {
        coEvery { api.updateUsage(any(), any()) } returns
            UsageDto(9L, 2, 2_000L, 6_000L, 7, "Vestuario", true)

        repository.updateUsage(9L, 2, 2_000L, 6_000L, 7, "Vestuario")

        coVerify { api.updateUsage(9L, UsageRequest(2, 2_000L, 6_000L, 7, "Vestuario")) }
    }

    @Test
    fun `el historial rechaza prendas invalidas categoria vacia y horas invertidas`() = runTest {
        failsWith<IllegalArgumentException> { repository.addUsage(1, 1_000L, 5_000L, 0, "Calzado") }
        failsWith<IllegalArgumentException> { repository.addUsage(1, 1_000L, 5_000L, 4, "") }
        failsWith<IllegalArgumentException> { repository.addUsage(1, 5_000L, 1_000L, 4, "Calzado") }
        failsWith<IllegalArgumentException> {
            repository.updateUsage(9L, 1, 5_000L, 1_000L, 4, "Calzado")
        }

        coVerify(exactly = 0) { api.createUsage(any()) }
        coVerify(exactly = 0) { api.updateUsage(any(), any()) }
    }

    @Test
    fun `deleteUsage elimina el registro y refresca`() = runTest {
        repository.deleteUsage(9L)

        coVerify { api.deleteUsage(9L) }
        coVerify { api.getHistory() }
    }

    @Test
    fun `el historial se consulta con el rango del dia completo`() = runTest {
        val day = now
        val start = UsageTime.startOfDay(day)
        val end = UsageTime.addDays(start, 1)
        every { dao.observeDailyUsage(1, start, end) } returns flowOf(listOf(openUsage))
        every { dao.observeDailyUsageCount(1, start, end) } returns flowOf(1)
        every { dao.observeAllDailyUsage(start, end) } returns flowOf(listOf(openUsage))

        assertEquals(Pair(start, end), repository.dayRange(day))
        assertTrue(start <= day && day < end)
        assertEquals(listOf(openUsage), repository.observeDailyHistory(1, day).first())
        assertEquals(1, repository.observeDailyCount(1, day).first())
        assertEquals(listOf(openUsage), repository.observeAllDailyHistory(day).first())
        verify { dao.observeAllDailyUsage(start, end) }
    }

    // ---------- FOTOS ----------

    @Test
    fun `las fotos se guardan solo en Room`() = runTest {
        val stored = RoomEntity(1, "Probador 01", "OCCUPIED", 500L, 3, "Vestuario", false)
        coEvery { dao.getRoom(1) } returns stored

        repository.saveOccupancyPhoto(1, "/fotos/a.jpg")
        repository.saveCleaningPhoto(1, "/fotos/b.jpg")

        coVerify { dao.save(stored.copy(occupancyPhotoPath = "/fotos/a.jpg")) }
        coVerify { dao.save(stored.copy(cleaningPhotoPath = "/fotos/b.jpg")) }
        coVerify(exactly = 0) { api.getRooms() }
    }

    @Test
    fun `guardar una foto de un probador inexistente no hace nada`() = runTest {
        repository.saveOccupancyPhoto(99, "/fotos/a.jpg")
        repository.saveCleaningPhoto(99, "/fotos/b.jpg")

        coVerify(exactly = 0) { dao.save(any()) }
    }
}
