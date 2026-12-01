package com.example.interfazcompose.data.repository

import com.example.interfazcompose.data.local.RoomDao
import com.example.interfazcompose.data.local.RoomEntity
import com.example.interfazcompose.data.local.RoomUsageEntity
import com.example.interfazcompose.data.remote.FittingRoomApi
import com.example.interfazcompose.data.remote.OccupancyRequest
import com.example.interfazcompose.data.remote.RoomNameRequest
import com.example.interfazcompose.data.remote.UsageRequest
import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.validation.UsageTime
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException

// ERROR: mensaje listo para mostrar al usuario cuando falla una operación.
class RepositoryException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

// REPOSITORY: conecta el ViewModel con el backend (Retrofit) y con Room.
//
// FUENTE DE VERDAD: el backend Spring Boot. Cada operación se envía primero
// al servidor; si responde bien, se vuelve a leer la lista y se copia en
// Room/SQLite. La pantalla observa Room, así que sigue mostrando los últimos
// datos conocidos aunque el servidor deje de responder.
class FittingRoomRepository(
    private val dao: RoomDao, // DAO de Room/SQLite.
    private val api: FittingRoomApi, // API del backend propio.
    private val clock: () -> Long = System::currentTimeMillis // Hora actual.
) {

    // FLOW: observa probadores de SQLite y los convierte al modelo.
    val rooms: Flow<List<FittingRoom>> =
        dao.observeAll().map { list ->
            list.map(RoomEntity::toDomain)
        }

    // ---------- SINCRONIZACIÓN ----------

    // REFRESH: lee probadores e historial del servidor y los copia en Room.
    // Las fotos solo existen en el teléfono, por eso se conservan sus rutas.
    suspend fun refresh() {
        val remoteRooms = remote { api.getRooms() }
        val remoteUsages = remote { api.getHistory() }

        val localById = dao.getAll().associateBy { it.id }
        val merged = remoteRooms.map { dto ->
            val local = localById[dto.id]
            RoomEntity.from(
                dto.toDomain().copy(
                    occupancyPhotoPath = local?.occupancyPhotoPath,
                    cleaningPhotoPath = local?.cleaningPhotoPath
                )
            )
        }

        // PROBADORES: guarda los recibidos y quita los que ya no existen.
        if (merged.isEmpty()) {
            dao.deleteAllRooms()
        } else {
            dao.saveAll(merged)
            dao.deleteRoomsNotIn(merged.map { it.id })
        }

        // HISTORIAL: mismo criterio.
        val usages = remoteUsages.map { it.toEntity() }
        if (usages.isEmpty()) {
            dao.deleteAllUsages()
        } else {
            dao.saveUsages(usages)
            dao.deleteUsagesNotIn(usages.map { it.id })
        }
    }

    // ---------- PROBADORES: CRUD ----------

    // CREATE: agrega un probador nuevo en el servidor.
    suspend fun createRoom(name: String) {
        val cleanName = validRoomName(name)
        remote { api.createRoom(RoomNameRequest(cleanName)) }
        refresh()
    }

    // UPDATE: cambia el nombre de un probador.
    suspend fun renameRoom(roomId: Int, name: String) {
        val cleanName = validRoomName(name)
        remote { api.renameRoom(roomId, RoomNameRequest(cleanName)) }
        refresh()
    }

    // DELETE: elimina un probador y su historial.
    suspend fun deleteRoom(roomId: Int) {
        remote { api.deleteRoom(roomId) }
        refresh()
    }

    // ---------- PROBADORES: cambios de estado ----------

    // ASIGNAR: ocupa el probador; el servidor crea el registro del historial.
    suspend fun assign(
        room: FittingRoom, // Modelo del probador.
        itemCount: Int, // Cantidad de prendas, número entero.
        category: String, // Categoría, texto.
        occupancyPhotoPath: String? = null // Ruta opcional; ? permite null.
    ) {
        // REQUIRE: rechaza cantidades fuera del rango permitido.
        require(itemCount in 1..12) {
            "Ingresa entre 1 y 12 prendas."
        }

        // REQUIRE: obliga a ingresar una categoría.
        require(category.isNotBlank()) {
            "La categoría es obligatoria."
        }

        remote {
            api.occupy(
                room.id,
                OccupancyRequest(itemCount, category.trim(), clock())
            )
        }
        refresh()

        // FOTOS: una ocupación nueva parte sin fotos anteriores.
        dao.getRoom(room.id)?.let { saved ->
            dao.save(
                saved.copy(
                    occupancyPhotoPath = occupancyPhotoPath,
                    cleaningPhotoPath = null
                )
            )
        }
    }

    // EDITAR: corrige las prendas del uso que está abierto en un probador.
    suspend fun editItemCount(
        roomId: Int, // Identificador del probador.
        newItemCount: Int // Nueva cantidad de prendas.
    ) {
        require(newItemCount in 1..12) {
            "Ingresa entre 1 y 12 prendas."
        }

        // ATENCIÓN ACTIVA: busca el uso que aún no tiene salida.
        val usage: RoomUsageEntity = dao.getActiveUsage(roomId)
            ?: throw RepositoryException("No existe una atención activa en este probador.")

        remote {
            api.updateUsage(
                usage.id,
                UsageRequest(
                    roomId = usage.roomId,
                    entryTime = usage.entryTime,
                    exitTime = null,
                    itemCount = newItemCount,
                    category = usage.category
                )
            )
        }
        refresh()
    }

    // LIBERAR: el servidor registra la salida y deja el probador en limpieza.
    suspend fun release(room: FittingRoom) {
        remote { api.release(room.id) }
        refresh()
    }

    // FIN LIMPIEZA: deja el probador disponible.
    suspend fun finishCleaning(room: FittingRoom) {
        remote { api.finishCleaning(room.id) }
        refresh()
    }

    // ALERTA: marca que ya se notificó una ocupación prolongada.
    // Si el servidor no responde se marca igual en el teléfono,
    // para no repetir la misma notificación una y otra vez.
    suspend fun markAlertSent(room: FittingRoom) {
        runCatching { remote { api.markAlert(room.id) } }
        dao.getRoom(room.id)?.let { saved ->
            dao.save(saved.copy(alertSent = true))
        }
    }

    // ---------- HISTORIAL: CRUD ----------

    // CREATE: agrega un uso ya terminado.
    suspend fun addUsage(
        roomId: Int,
        entryTime: Long,
        exitTime: Long,
        itemCount: Int,
        category: String
    ) {
        validUsage(itemCount, category, entryTime, exitTime)
        remote {
            api.createUsage(
                UsageRequest(roomId, entryTime, exitTime, itemCount, category.trim())
            )
        }
        refresh()
    }

    // UPDATE: corrige un registro; sirve también para usos que ya terminaron.
    suspend fun updateUsage(
        usageId: Long,
        roomId: Int,
        entryTime: Long,
        exitTime: Long?, // null si el uso sigue abierto.
        itemCount: Int,
        category: String
    ) {
        validUsage(itemCount, category, entryTime, exitTime)
        remote {
            api.updateUsage(
                usageId,
                UsageRequest(roomId, entryTime, exitTime, itemCount, category.trim())
            )
        }
        refresh()
    }

    // DELETE: elimina un registro del historial.
    suspend fun deleteUsage(usageId: Long) {
        remote { api.deleteUsage(usageId) }
        refresh()
    }

    // READ: observa las atenciones de un probador en un día.
    fun observeDailyHistory(
        roomId: Int, // Identificador del probador.
        dayMillis: Long // Fecha seleccionada en milisegundos.
    ): Flow<List<RoomUsageEntity>> {
        val (start, end) = dayRange(dayMillis)
        return dao.observeDailyUsage(roomId, start, end)
    }

    // READ: observa cuántas atenciones tuvo un probador.
    fun observeDailyCount(
        roomId: Int,
        dayMillis: Long
    ): Flow<Int> {
        val (start, end) = dayRange(dayMillis)
        return dao.observeDailyUsageCount(roomId, start, end)
    }

    // READ: observa todas las atenciones de un día.
    fun observeAllDailyHistory(
        dayMillis: Long
    ): Flow<List<RoomUsageEntity>> {
        val (start, end) = dayRange(dayMillis)
        return dao.observeAllDailyUsage(start, end)
    }

    // FECHAS: calcula inicio del día y comienzo del siguiente.
    fun dayRange(dayMillis: Long): Pair<Long, Long> {
        val start: Long = UsageTime.startOfDay(dayMillis)
        val end: Long = UsageTime.addDays(start, 1)
        return Pair(start, end)
    }

    // ---------- FOTOS (solo en el teléfono) ----------

    // FOTO OCUPACIÓN: guarda la ruta de la imagen en SQLite.
    suspend fun saveOccupancyPhoto(
        roomId: Int, // Identificador del probador.
        path: String // Ruta de la imagen.
    ) {
        val room = dao.getRoom(roomId) ?: return
        dao.save(room.copy(occupancyPhotoPath = path))
    }

    // FOTO LIMPIEZA: guarda la ruta de la imagen en SQLite.
    suspend fun saveCleaningPhoto(
        roomId: Int,
        path: String
    ) {
        val room = dao.getRoom(roomId) ?: return
        dao.save(room.copy(cleaningPhotoPath = path))
    }

    // ---------- APOYO ----------

    // NOMBRE: valida y limpia el nombre de un probador.
    private fun validRoomName(name: String): String {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "El nombre es obligatorio." }
        require(cleanName.length <= 40) { "El nombre admite hasta 40 caracteres." }
        return cleanName
    }

    // REGISTRO: valida los datos de un uso antes de enviarlo.
    private fun validUsage(
        itemCount: Int,
        category: String,
        entryTime: Long,
        exitTime: Long?
    ) {
        require(itemCount in 1..12) { "Ingresa entre 1 y 12 prendas." }
        require(category.isNotBlank()) { "La categoría es obligatoria." }
        require(exitTime == null || exitTime >= entryTime) {
            "La salida no puede ser anterior a la entrada."
        }
    }

    // RED: ejecuta una llamada al backend y traduce sus errores a mensajes.
    private suspend fun <T> remote(block: suspend () -> T): T =
        try {
            block()
        } catch (error: HttpException) {
            // El backend responde { "message": "..." } en cada error.
            throw RepositoryException(serverMessage(error), error)
        } catch (error: IOException) {
            throw RepositoryException(OFFLINE_MESSAGE, error)
        }

    // MENSAJE: extrae el texto "message" del JSON de error del backend.
    private fun serverMessage(error: HttpException): String {
        val body: String? = runCatching {
            error.response()?.errorBody()?.string()
        }.getOrNull()

        val message: String? = runCatching {
            JsonParser.parseString(body).asJsonObject.get("message").asString
        }.getOrNull()

        return message?.takeIf { it.isNotBlank() }
            ?: "El servidor rechazó la operación (código ${error.code()})."
    }

    companion object {
        const val OFFLINE_MESSAGE =
            "Sin conexión con el servidor. Revisa que el backend esté encendido."
    }
}

// ESTADO: indica si una excepción corresponde a falta de conexión.
// Se revisa toda la cadena de causas porque las corrutinas pueden envolver
// la excepción original al cambiar de dispatcher.
fun Throwable.isOffline(): Boolean =
    this is RepositoryException &&
        generateSequence(cause) { it.cause }.any { it is IOException }
