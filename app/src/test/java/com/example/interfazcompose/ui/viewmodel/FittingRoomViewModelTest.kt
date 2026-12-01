package com.example.interfazcompose.ui.viewmodel

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.interfazcompose.data.local.RoomUsageEntity
import com.example.interfazcompose.data.repository.FittingRoomRepository
import com.example.interfazcompose.data.repository.RepositoryException
import com.example.interfazcompose.data.repository.WeatherRepository
import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.model.RoomStatus
import com.example.interfazcompose.domain.model.StoreWeather
import com.example.interfazcompose.domain.validation.UsageTime
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

// PRUEBAS UNITARIAS del ViewModel.
// MockK reemplaza a los repositorios; el dispatcher de prueba ejecuta las
// corrutinas de inmediato, sin hilos reales ni esperas.
@OptIn(ExperimentalCoroutinesApi::class)
class FittingRoomViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    // Hora fija para que las pruebas no dependan del reloj real.
    private var now = 1_700_000_000_000L
    private val today get() = UsageTime.startOfDay(now)

    private lateinit var repository: FittingRoomRepository
    private lateinit var weatherRepository: WeatherRepository
    private lateinit var roomsFlow: MutableStateFlow<List<FittingRoom>>

    // Probadores que el notificador recibió, y la respuesta que entrega.
    private val notified = mutableListOf<FittingRoom>()
    private var notifierResult = true

    private val free = FittingRoom(1, "Probador 01", RoomStatus.AVAILABLE)
    private val weather = StoreWeather(21.0, 22.0, 5.0, 0)
    private val offline = RepositoryException("Sin conexión", IOException("sin red"))
    private val finished = RoomUsageEntity(
        id = 9L, roomId = 1, entryTime = 0L, exitTime = 0L,
        itemCount = 4, category = "Vestuario"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)

        roomsFlow = MutableStateFlow(emptyList())
        repository = mockk(relaxUnitFun = true)
        weatherRepository = mockk()

        every { repository.rooms } returns roomsFlow
        every { repository.observeAllDailyHistory(any()) } returns MutableStateFlow(emptyList())
        coEvery { weatherRepository.currentWeather() } returns weather
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(autoRefreshMillis: Long = 0L) = FittingRoomViewModel(
        repository = repository,
        weatherRepository = weatherRepository,
        notifier = { room -> notified += room; notifierResult },
        ioDispatcher = dispatcher,
        autoRefreshMillis = autoRefreshMillis,
        clock = { now }
    )

    // ---------- CARGA INICIAL Y CONEXIÓN ----------

    @Test
    fun `al iniciar carga los datos del servidor y queda conectado`() = runTest(dispatcher) {
        val vm = viewModel()

        coVerify(exactly = 1) { repository.refresh() }
        assertEquals(true, vm.connected.value)
        assertNull(vm.message.value)
        assertEquals(now, vm.now.value)
    }

    @Test
    fun `si el servidor no responde avisa y marca sin conexion`() = runTest(dispatcher) {
        coEvery { repository.refresh() } throws offline

        val vm = viewModel()

        assertEquals(false, vm.connected.value)
        assertEquals("Sin conexión", vm.message.value)

        vm.consumeMessage()
        assertNull(vm.message.value)
    }

    @Test
    fun `el refresco silencioso no repite el mensaje de error`() = runTest(dispatcher) {
        val vm = viewModel()
        coEvery { repository.refresh() } throws offline
        now += 15_000L

        vm.tick()

        assertEquals(now, vm.now.value)
        assertEquals(false, vm.connected.value)
        assertNull(vm.message.value)
    }

    @Test
    fun `un error sin texto usa el mensaje generico`() = runTest(dispatcher) {
        coEvery { repository.refresh() } throws IllegalStateException()

        val vm = viewModel()

        assertEquals("No se pudo completar la operación.", vm.message.value)
    }

    @Test
    fun `el refresco automatico consulta el servidor cada intervalo`() = runTest(dispatcher) {
        val vm = viewModel(autoRefreshMillis = 1_000L)
        coVerify(exactly = 1) { repository.refresh() }

        advanceTimeBy(2_500L)

        coVerify(exactly = 3) { repository.refresh() }
        vm.viewModelScope.cancel()
    }

    @Test
    fun `una corrutina cancelada no se muestra como error`() = runTest(dispatcher) {
        coEvery { repository.refresh() } coAnswers { awaitCancellation() }
        val vm = viewModel()

        vm.viewModelScope.cancel(CancellationException("pantalla cerrada"))

        assertNull(vm.connected.value)
        assertNull(vm.message.value)
    }

    @Test
    fun `los probadores del repositorio llegan a la pantalla`() = runTest(dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.rooms.collect { } }

        roomsFlow.value = listOf(free)

        assertEquals(listOf(free), vm.rooms.value)
    }

    // ---------- API EXTERNA ----------

    @Test
    fun `el clima de la API externa queda listo para mostrarse`() = runTest(dispatcher) {
        val vm = viewModel()

        assertEquals(WeatherUiState.Ready(weather), vm.weather.value)
    }

    @Test
    fun `si la API externa falla se muestra el error y se puede reintentar`() = runTest(dispatcher) {
        coEvery { weatherRepository.currentWeather() } throws
            RepositoryException("No se pudo consultar el clima.")
        val vm = viewModel()
        assertEquals(WeatherUiState.Failed("No se pudo consultar el clima."), vm.weather.value)

        coEvery { weatherRepository.currentWeather() } throws IllegalStateException()
        vm.loadWeather()
        assertEquals(WeatherUiState.Failed("No se pudo consultar el clima."), vm.weather.value)

        coEvery { weatherRepository.currentWeather() } returns weather
        vm.loadWeather()
        assertEquals(WeatherUiState.Ready(weather), vm.weather.value)
    }

    // ---------- ALERTAS ----------

    @Test
    fun `una ocupacion de mas de 30 minutos se notifica y queda marcada`() = runTest(dispatcher) {
        val late = FittingRoom(1, "Probador 01", RoomStatus.OCCUPIED, now - 31 * 60_000L, 3, "Vestuario")
        val recent = FittingRoom(2, "Probador 02", RoomStatus.OCCUPIED, now - 5 * 60_000L, 2, "Calzado")
        val alreadyAlerted = late.copy(id = 3, alertSent = true)
        viewModel()

        roomsFlow.value = listOf(late, recent, alreadyAlerted)

        assertEquals(listOf(late), notified)
        coVerify(exactly = 1) { repository.markAlertSent(late) }
    }

    @Test
    fun `si la notificacion no se pudo mostrar la alerta no se marca`() = runTest(dispatcher) {
        notifierResult = false
        val late = FittingRoom(1, "Probador 01", RoomStatus.OCCUPIED, now - 31 * 60_000L, 3, "Vestuario")
        viewModel()

        roomsFlow.value = listOf(late)

        assertEquals(listOf(late), notified)
        coVerify(exactly = 0) { repository.markAlertSent(any()) }
    }

    // ---------- ASIGNAR ----------

    @Test
    fun `assign con datos invalidos muestra errores y no llama al repositorio`() = runTest(dispatcher) {
        val vm = viewModel()
        var result: Boolean? = null

        vm.assign(free, "0", "") { result = it }

        assertEquals(false, result)
        assertTrue(vm.formErrors.value.containsKey("items"))
        assertTrue(vm.formErrors.value.containsKey("category"))
        coVerify(exactly = 0) { repository.assign(any(), any(), any(), any()) }
    }

    @Test
    fun `assign sin probador seleccionado se rechaza`() = runTest(dispatcher) {
        val vm = viewModel()
        var result: Boolean? = null

        vm.assign(null, "3", "Vestuario") { result = it }

        assertEquals(false, result)
        assertTrue(vm.formErrors.value.containsKey("room"))
    }

    @Test
    fun `assign valido ocupa el probador`() = runTest(dispatcher) {
        val vm = viewModel()
        var result: Boolean? = null

        vm.assign(free, "3", "Vestuario", "/fotos/a.jpg") { result = it }

        assertEquals(true, result)
        assertTrue(vm.formErrors.value.isEmpty())
        coVerify { repository.assign(free, 3, "Vestuario", "/fotos/a.jpg") }
    }

    @Test
    fun `assign muestra junto al formulario el error del servidor`() = runTest(dispatcher) {
        coEvery { repository.assign(any(), any(), any(), any()) } throws
            RepositoryException("El probador no esta disponible")
        val vm = viewModel()
        var result: Boolean? = null

        vm.assign(free, "3", "Vestuario") { result = it }

        assertEquals(false, result)
        assertEquals("El probador no esta disponible", vm.formErrors.value["room"])
        // Un rechazo del servidor no significa que se perdió la conexión.
        assertEquals(true, vm.connected.value)
    }

    @Test
    fun `una operacion sin conexion marca la app como desconectada`() = runTest(dispatcher) {
        coEvery { repository.assign(any(), any(), any(), any()) } throws offline
        val vm = viewModel()

        vm.assign(free, "3", "Vestuario") { }

        assertEquals(false, vm.connected.value)
    }

    // ---------- CORREGIR PRENDAS, LIBERAR Y LIMPIAR ----------

    @Test
    fun `editItemCount valida la cantidad antes de enviarla`() = runTest(dispatcher) {
        val vm = viewModel()
        val results = mutableListOf<Boolean>()

        vm.editItemCount(1, "abc") { results += it }
        vm.editItemCount(1, "13") { results += it }

        assertEquals(listOf(false, false), results)
        assertEquals("Ingresa entre 1 y 12 prendas.", vm.editError.value)
        coVerify(exactly = 0) { repository.editItemCount(any(), any()) }

        vm.clearEditError()
        assertNull(vm.editError.value)
    }

    @Test
    fun `editItemCount corrige las prendas o muestra el error del servidor`() = runTest(dispatcher) {
        val vm = viewModel()
        val results = mutableListOf<Boolean>()

        vm.editItemCount(1, "5") { results += it }
        coVerify { repository.editItemCount(1, 5) }
        assertNull(vm.editError.value)

        coEvery { repository.editItemCount(any(), any()) } throws
            RepositoryException("No existe una atención activa en este probador.")
        vm.editItemCount(1, "6") { results += it }

        assertEquals(listOf(true, false), results)
        assertEquals("No existe una atención activa en este probador.", vm.editError.value)
    }

    @Test
    fun `release y finishCleaning delegan en el repositorio`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.release(free)
        vm.finishCleaning(free)

        coVerify { repository.release(free) }
        coVerify { repository.finishCleaning(free) }
        assertNull(vm.message.value)
    }

    @Test
    fun `release y finishCleaning avisan cuando fallan`() = runTest(dispatcher) {
        coEvery { repository.release(any()) } throws RepositoryException("Solo se puede finalizar un probador ocupado")
        coEvery { repository.finishCleaning(any()) } throws RepositoryException("El probador no esta marcado en limpieza")
        val vm = viewModel()

        vm.release(free)
        assertEquals("Solo se puede finalizar un probador ocupado", vm.message.value)

        vm.finishCleaning(free)
        assertEquals("El probador no esta marcado en limpieza", vm.message.value)
    }

    // ---------- CRUD DE PROBADORES ----------

    @Test
    fun `createRoom exige un nombre`() = runTest(dispatcher) {
        val vm = viewModel()
        var result: Boolean? = null

        vm.createRoom("   ") { result = it }

        assertEquals(false, result)
        assertEquals("Escribe un nombre para el probador.", vm.roomNameError.value)
        coVerify(exactly = 0) { repository.createRoom(any()) }

        vm.clearRoomNameError()
        assertNull(vm.roomNameError.value)
    }

    @Test
    fun `createRoom y renameRoom envian el nombre limpio`() = runTest(dispatcher) {
        val vm = viewModel()
        val results = mutableListOf<Boolean>()

        vm.createRoom(" Probador 09 ") { results += it }
        vm.renameRoom(1, " Probador VIP ") { results += it }

        assertEquals(listOf(true, true), results)
        assertNull(vm.roomNameError.value)
        coVerify { repository.createRoom("Probador 09") }
        coVerify { repository.renameRoom(1, "Probador VIP") }
    }

    @Test
    fun `createRoom muestra el error del servidor cuando el nombre ya existe`() = runTest(dispatcher) {
        coEvery { repository.createRoom(any()) } throws
            RepositoryException("Ya existe un probador llamado Probador 01")
        val vm = viewModel()
        var result: Boolean? = null

        vm.createRoom("Probador 01") { result = it }

        assertEquals(false, result)
        assertEquals("Ya existe un probador llamado Probador 01", vm.roomNameError.value)
    }

    @Test
    fun `deleteRoom elimina el probador o avisa el motivo`() = runTest(dispatcher) {
        val vm = viewModel()
        val results = mutableListOf<Boolean>()

        vm.deleteRoom(free) { results += it }
        coVerify { repository.deleteRoom(1) }
        assertNull(vm.message.value)

        coEvery { repository.deleteRoom(any()) } throws
            RepositoryException("No se puede eliminar un probador ocupado")
        vm.deleteRoom(free) { results += it }

        assertEquals(listOf(true, false), results)
        assertEquals("No se puede eliminar un probador ocupado", vm.message.value)
    }

    // ---------- CRUD DEL HISTORIAL ----------

    @Test
    fun `el historial parte en hoy y no avanza mas alla de hoy`() = runTest(dispatcher) {
        val vm = viewModel()
        assertEquals(today, vm.selectedDay.value)

        vm.changeDay(1)
        assertEquals(today, vm.selectedDay.value)

        vm.changeDay(-1)
        assertEquals(UsageTime.startOfDay(UsageTime.addDays(today, -1)), vm.selectedDay.value)

        vm.changeDay(1)
        assertEquals(today, vm.selectedDay.value)
    }

    @Test
    fun `el historial mostrado sigue al dia seleccionado`() = runTest(dispatcher) {
        val yesterday = UsageTime.startOfDay(UsageTime.addDays(today, -1))
        val todayUsage = finished.copy(id = 1L)
        val yesterdayUsage = finished.copy(id = 2L)
        every { repository.observeAllDailyHistory(today) } returns MutableStateFlow(listOf(todayUsage))
        every { repository.observeAllDailyHistory(yesterday) } returns MutableStateFlow(listOf(yesterdayUsage))
        val vm = viewModel()
        backgroundScope.launch { vm.dailyHistory.collect { } }

        assertEquals(listOf(todayUsage), vm.dailyHistory.value)

        vm.changeDay(-1)
        assertEquals(listOf(yesterdayUsage), vm.dailyHistory.value)
    }

    @Test
    fun `saveUsage con datos invalidos muestra los errores por campo`() = runTest(dispatcher) {
        val vm = viewModel()
        var result: Boolean? = null

        vm.saveUsage(null, null, "20", "", "25:00", "") { result = it }

        assertEquals(false, result)
        assertEquals(setOf("room", "items", "category", "entry", "exit"), vm.usageErrors.value.keys)
        coVerify(exactly = 0) { repository.addUsage(any(), any(), any(), any(), any()) }

        vm.clearUsageErrors()
        assertTrue(vm.usageErrors.value.isEmpty())
    }

    @Test
    fun `saveUsage agrega un uso terminado en el dia seleccionado`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.changeDay(-1)
        val day = vm.selectedDay.value
        var result: Boolean? = null

        vm.saveUsage(null, 1, "4", "Calzado", "10:15", "10:40") { result = it }

        assertEquals(true, result)
        assertTrue(vm.usageErrors.value.isEmpty())
        coVerify {
            repository.addUsage(
                1,
                UsageTime.toMillis(day, "10:15")!!,
                UsageTime.toMillis(day, "10:40")!!,
                4,
                "Calzado"
            )
        }
    }

    @Test
    fun `saveUsage corrige las prendas de un uso que ya termino`() = runTest(dispatcher) {
        val usage = finished.copy(
            entryTime = UsageTime.toMillis(today, "09:00")!!,
            exitTime = UsageTime.toMillis(today, "09:30")!!
        )
        val vm = viewModel()
        var result: Boolean? = null

        vm.saveUsage(usage, 2, "7", "Calzado", "09:05", "09:45") { result = it }

        assertEquals(true, result)
        coVerify {
            repository.updateUsage(
                9L,
                2,
                UsageTime.toMillis(today, "09:05")!!,
                UsageTime.toMillis(today, "09:45"),
                7,
                "Calzado"
            )
        }
    }

    @Test
    fun `saveUsage en un uso abierto no pide ni envia hora de salida`() = runTest(dispatcher) {
        val open = finished.copy(entryTime = UsageTime.toMillis(today, "09:00")!!, exitTime = null)
        val vm = viewModel()
        var result: Boolean? = null

        vm.saveUsage(open, 1, "6", "Vestuario", "09:10", "") { result = it }

        assertEquals(true, result)
        coVerify {
            repository.updateUsage(9L, 1, UsageTime.toMillis(today, "09:10")!!, null, 6, "Vestuario")
        }
    }

    @Test
    fun `saveUsage muestra el error del servidor en el formulario`() = runTest(dispatcher) {
        coEvery { repository.addUsage(any(), any(), any(), any(), any()) } throws
            RepositoryException("No existe el probador 1")
        val vm = viewModel()
        var result: Boolean? = null

        vm.saveUsage(null, 1, "4", "Calzado", "10:15", "10:40") { result = it }

        assertEquals(false, result)
        assertEquals("No existe el probador 1", vm.usageErrors.value["general"])
    }

    @Test
    fun `deleteUsage elimina el registro o avisa el motivo`() = runTest(dispatcher) {
        val vm = viewModel()
        val results = mutableListOf<Boolean>()

        vm.deleteUsage(finished) { results += it }
        coVerify { repository.deleteUsage(9L) }

        coEvery { repository.deleteUsage(any()) } throws RepositoryException("El uso sigue abierto")
        vm.deleteUsage(finished) { results += it }

        assertEquals(listOf(true, false), results)
        assertEquals("El uso sigue abierto", vm.message.value)
    }

    // ---------- FOTOS Y FACTORY ----------

    @Test
    fun `las fotos se guardan mediante el repositorio`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.saveOccupancyPhoto(1, "/fotos/a.jpg")
        vm.saveCleaningPhoto(1, "/fotos/b.jpg")

        coVerify { repository.saveOccupancyPhoto(1, "/fotos/a.jpg") }
        coVerify { repository.saveCleaningPhoto(1, "/fotos/b.jpg") }
    }

    @Test
    fun `la factory crea el ViewModel con sus dependencias`() = runTest(dispatcher) {
        val factory = FittingRoomViewModelFactory(
            mockk<Application>(relaxed = true), repository, weatherRepository
        )

        val vm = factory.create(FittingRoomViewModel::class.java)

        assertFalse(vm.rooms.value.isNotEmpty())
        vm.viewModelScope.cancel()
    }
}
