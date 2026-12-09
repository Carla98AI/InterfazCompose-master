package com.example.interfazcompose.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel //nace , vive o muere una pantalla
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.interfazcompose.data.local.RoomUsageEntity
import com.example.interfazcompose.data.repository.FittingRoomRepository
import com.example.interfazcompose.data.repository.WeatherRepository
import com.example.interfazcompose.data.repository.isOffline
import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.model.StoreWeather
import com.example.interfazcompose.domain.validation.AssignmentValidator
import com.example.interfazcompose.domain.validation.UsageTime
import com.example.interfazcompose.domain.validation.UsageValidator
import com.example.interfazcompose.platform.OccupancyNotifications
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//60

// ESTADO DEL CLIMA: lo que muestra la tarjeta de la API externa.
sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Ready(val weather: StoreWeather) : WeatherUiState
    data class Failed(val message: String) : WeatherUiState
}

// VIEWMODEL: controla estados y acciones de los probadores.
// Recibe sus dependencias por constructor para poder probarlo con MockK:
// repositorios, notificador, validadores, dispatcher y reloj.
class FittingRoomViewModel(
    private val repository: FittingRoomRepository,
    private val weatherRepository: WeatherRepository,
    // NOTIFICADOR: muestra el aviso de ocupación prolongada; true si lo mostró.
    private val notifier: (FittingRoom) -> Boolean,
    // VALIDATOR: valida las reglas de negocio para asignar un probador.
    private val validator: AssignmentValidator = AssignmentValidator(),
    // USAGEVALIDATOR: valida los datos de los registros del historial.
    private val usageValidator: UsageValidator = UsageValidator(),
    // DISPATCHER: hilo donde se ejecutan red y base de datos.
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    // REFRESCO: cada cuántos milisegundos se consulta el servidor; 0 lo desactiva.
    private val autoRefreshMillis: Long = 15_000L,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {
    //FittingRoomViewModel hereda de la clase ViewModel, perteneciente a Android
    // Jetpack, lo que nos permite administrar los estados y utilizar herramientas como viewModelScope.


    // STATEFLOW: probadores observables; stateIn adapta el flujo del Repository.
    val rooms: StateFlow<List<FittingRoom>> = repository.rooms.stateIn( //se asigna un valor.
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    // MUTABLESTATEFLOW: guarda la hora actual y permite actualizarla.
    private val _now: MutableStateFlow<Long> = MutableStateFlow(clock())

    // STATEFLOW: expone la hora a la Vista en modo solo lectura.
    val now: StateFlow<Long> = _now.asStateFlow()

    // CONEXIÓN: null al iniciar, true si el servidor respondió, false si no.
    private val _connected: MutableStateFlow<Boolean?> = MutableStateFlow(null)
    val connected: StateFlow<Boolean?> = _connected.asStateFlow()

    // MENSAJE: texto de error para mostrar una vez en pantalla.
    private val _message: MutableStateFlow<String?> = MutableStateFlow(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    // VALIDACIONES: errores por campo del formulario de asignación.
    private val _formErrors: MutableStateFlow<Map<String, String>> =
        MutableStateFlow(emptyMap())
    val formErrors: StateFlow<Map<String, String>> =
        _formErrors.asStateFlow()

    // VALIDACIONES: errores por campo del formulario del historial.
    private val _usageErrors: MutableStateFlow<Map<String, String>> =
        MutableStateFlow(emptyMap())
    val usageErrors: StateFlow<Map<String, String>> =
        _usageErrors.asStateFlow()

    // ERROR DE EDICIÓN: mensaje si falla la corrección de prendas.
    private val _editError: MutableStateFlow<String?> =
        MutableStateFlow(null)
    val editError: StateFlow<String?> = _editError.asStateFlow()

    // ERROR DE NOMBRE: mensaje del formulario para crear o renombrar probadores.
    private val _roomNameError: MutableStateFlow<String?> =
        MutableStateFlow(null)
    val roomNameError: StateFlow<String?> = _roomNameError.asStateFlow()

    // DÍA: fecha cuyo historial se está revisando.
    private val _selectedDay: MutableStateFlow<Long> =
        MutableStateFlow(UsageTime.startOfDay(clock()))
    val selectedDay: StateFlow<Long> = _selectedDay.asStateFlow()

    // HISTORIAL: usos del día seleccionado. flatMapLatest cambia de consulta
    // cada vez que cambia el día, sin dejar consultas anteriores abiertas.
    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyHistory: StateFlow<List<RoomUsageEntity>> = _selectedDay
        .flatMapLatest { day -> repository.observeAllDailyHistory(day) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    // CLIMA: estado de la tarjeta alimentada por la API externa.
    private val _weather: MutableStateFlow<WeatherUiState> =
        MutableStateFlow(WeatherUiState.Loading)
    val weather: StateFlow<WeatherUiState> = _weather.asStateFlow()

    // INIT: se ejecuta al crear el ViewModel.
    init {
        // SERVIDOR: primera carga de probadores e historial.
        refresh()

        // API EXTERNA: primera consulta del clima.
        loadWeather()

        if (autoRefreshMillis > 0) {
            // CORRUTINA: se cancela al destruirse el ViewModel.
            viewModelScope.launch {
                // RELOJ: actualiza la hora y vuelve a consultar el servidor.
                while (true) {
                    delay(autoRefreshMillis)
                    tick()
                }
            }
        }

        viewModelScope.launch {
            // COLLECT: observa cambios de probadores para revisar alertas.
            rooms.collect { list -> checkAlerts(list) }
        }
    }

    // TICK: avanza el reloj de la pantalla y refresca los datos.
    fun tick(): Job {
        _now.value = clock()
        return refresh(silent = true)
    }

    // ALERTAS: notifica ocupaciones largas que aún no fueron avisadas.
    private suspend fun checkAlerts(list: List<FittingRoom>) {
        val time: Long = clock()

        // FILTER: detecta ocupaciones largas sin alerta previa.
        list.filter {
            !it.alertSent && it.hasExceededLimit(time)
        }.forEach { room ->
            if (notifier(room)) {
                // REPOSITORY: registra que ya se notificó este probador.
                withContext(ioDispatcher) {
                    repository.markAlertSent(room)
                }
            }
        }
    }

    // ---------- SERVIDOR ----------

    // REFRESH: vuelve a leer probadores e historial desde el backend.
    // silent = true evita repetir el mensaje de error en cada refresco automático.

    fun refresh(silent: Boolean = false): Job = viewModelScope.launch {

        android.util.Log.d("SYNC_DEBUG", "Iniciando sincronizacion")

        val result = runCatching {
            withContext(ioDispatcher) { repository.refresh() }
        }

        result.rethrowIfCancelled()

        if (result.isSuccess) {
            android.util.Log.d("SYNC_DEBUG", "Sincronizacion exitosa")
        } else {
            android.util.Log.e(
                "SYNC_DEBUG",
                "Error de sincronizacion",
                result.exceptionOrNull()
            )
        }

        _connected.value = result.isSuccess

        if (result.isFailure && !silent) {
            _message.value = result.errorText()
        }
    }


    // MENSAJE: la Vista avisa que ya mostró el texto.
    fun consumeMessage() {
        _message.value = null
    }

    // ACCIÓN: ejecuta una operación del Repository y entrega el resultado.
    // Devuelve el mensaje de error, o null si todo salió bien.
    private suspend fun runAction(block: suspend () -> Unit): String? {
        val result = runCatching {
            withContext(ioDispatcher) { block() }
        }
        result.rethrowIfCancelled()

        val error: Throwable = result.exceptionOrNull() ?: run {
            _connected.value = true
            return null
        }
        if (error.isOffline()) _connected.value = false
        return result.errorText()
    }

    // ---------- PROBADORES: CRUD ----------

    // CREATE: agrega un probador nuevo.
    fun createRoom(
        name: String,
        onResult: (Boolean) -> Unit = {}
    ) = saveRoomName(name, onResult) { cleanName ->
        repository.createRoom(cleanName)
    }

    // UPDATE: cambia el nombre de un probador.
    fun renameRoom(
        roomId: Int,
        name: String,
        onResult: (Boolean) -> Unit = {}
    ) = saveRoomName(name, onResult) { cleanName ->
        repository.renameRoom(roomId, cleanName)
    }

    // NOMBRE: valida el texto y ejecuta crear o renombrar.
    private fun saveRoomName(
        name: String,
        onResult: (Boolean) -> Unit,
        action: suspend (String) -> Unit
    ) = viewModelScope.launch {
        val cleanName: String = name.trim()
        if (cleanName.isEmpty()) {
            _roomNameError.value = "Escribe un nombre para el probador."
            onResult(false)
            return@launch
        }

        val error: String? = runAction { action(cleanName) }
        _roomNameError.value = error
        onResult(error == null)
    }

    // FORMULARIO: limpia el error al abrir o cerrar el diálogo de nombre.
    fun clearRoomNameError() {
        _roomNameError.value = null
    }

    // DELETE: elimina un probador junto con su historial.
    fun deleteRoom(
        room: FittingRoom,
        onResult: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        val error: String? = runAction { repository.deleteRoom(room.id) }
        if (error != null) _message.value = error
        onResult(error == null)
    }

    // ---------- PROBADORES: cambios de estado ----------

    // ASSIGN (CREATE): valida prendas y registra una asignación.
    fun assign(
        room: FittingRoom?,
        itemCount: String,
        category: String,
        occupancyPhotoPath: String? = null,
        onResult: (Boolean) -> Unit
    ) = viewModelScope.launch {
        // VALIDATOR: comprueba probador, cantidad y categoría.
        val errors: Map<String, String> =
            validator.validate(room?.id, itemCount, category)

        _formErrors.value = errors

        if (errors.isNotEmpty() || room == null) {
            onResult(false)
            return@launch
        }

        val error: String? = runAction {
            repository.assign(
                room,
                itemCount.toInt(),
                category,
                occupancyPhotoPath
            )
        }

        // El error del servidor se muestra junto al formulario.
        _formErrors.value =
            if (error == null) emptyMap() else mapOf("room" to error)
        onResult(error == null)
    }

    // EDIT (UPDATE): corrige prendas sin registrar otra atención.
    fun editItemCount(
        roomId: Int,
        newItemCount: String,
        onResult: (Boolean) -> Unit
    ) = viewModelScope.launch {
        // TOINTORNULL: convierte texto; null si no es número.
        val quantity: Int? = newItemCount.toIntOrNull()

        if (quantity == null || quantity !in 1..12) {
            _editError.value = "Ingresa entre 1 y 12 prendas."
            onResult(false)
            return@launch
        }

        val error: String? = runAction {
            repository.editItemCount(roomId, quantity)
        }
        _editError.value = error
        onResult(error == null)
    }

    // FORMULARIO: limpia el error al abrir o cerrar el diálogo de prendas.
    fun clearEditError() {
        _editError.value = null
    }

    // RELEASE: libera el probador y registra la salida.
    fun release(room: FittingRoom) = viewModelScope.launch {
        runAction { repository.release(room) }?.let { _message.value = it }
    }

    // CLEANING: finaliza la limpieza y habilita el probador.
    fun finishCleaning(room: FittingRoom) = viewModelScope.launch {
        runAction { repository.finishCleaning(room) }?.let { _message.value = it }
    }

    // ---------- HISTORIAL: CRUD ----------

    // DÍA: retrocede o avanza en el historial; no pasa de hoy.
    fun changeDay(days: Int) {
        val today: Long = UsageTime.startOfDay(clock())
        val target: Long =
            UsageTime.startOfDay(UsageTime.addDays(_selectedDay.value, days))
        _selectedDay.value = minOf(target, today)
    }

    // CREATE / UPDATE: guarda un registro del historial.
    // usage == null agrega un uso terminado; si no, corrige el registro indicado.
    fun saveUsage(
        usage: RoomUsageEntity?,
        roomId: Int?,
        itemCount: String,
        category: String,
        entryText: String,
        exitText: String,
        onResult: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        // Un uso abierto no tiene hora de salida todavía.
        val isOpen: Boolean = usage != null && usage.exitTime == null

        // VALIDATOR: revisa probador, prendas, categoría y horas.
        val errors: Map<String, String> = usageValidator.validate(
            roomId, itemCount, category, entryText, exitText,
            requireExit = !isOpen
        )
        _usageErrors.value = errors

        if (errors.isNotEmpty() || roomId == null) {
            onResult(false)
            return@launch
        }

        // DÍA: un registro corregido conserva su fecha original.
        val day: Long = usage?.entryTime ?: _selectedDay.value
        val entryTime: Long = UsageTime.toMillis(day, entryText) ?: day
        val exitTime: Long? =
            if (isOpen) null else UsageTime.toMillis(day, exitText)

        val error: String? = runAction {
            if (usage == null) {
                repository.addUsage(
                    roomId, entryTime, exitTime ?: entryTime,
                    itemCount.toInt(), category
                )
            } else {
                repository.updateUsage(
                    usage.id, roomId, entryTime, exitTime,
                    itemCount.toInt(), category
                )
            }
        }

        _usageErrors.value =
            if (error == null) emptyMap() else mapOf("general" to error)
        onResult(error == null)
    }

    // FORMULARIO: limpia los errores al abrir o cerrar el diálogo del historial.
    fun clearUsageErrors() {
        _usageErrors.value = emptyMap()
    }

    // DELETE: elimina un registro del historial.
    fun deleteUsage(
        usage: RoomUsageEntity,
        onResult: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        val error: String? = runAction { repository.deleteUsage(usage.id) }
        if (error != null) _message.value = error
        onResult(error == null)
    }

    // ---------- API EXTERNA ----------

    // CLIMA: consulta Open-Meteo y actualiza la tarjeta del inicio.
    fun loadWeather() = viewModelScope.launch {
        _weather.value = WeatherUiState.Loading

        val result = runCatching {
            withContext(ioDispatcher) { weatherRepository.currentWeather() }
        }
        result.rethrowIfCancelled()

        _weather.value = result.fold(
            onSuccess = { WeatherUiState.Ready(it) },
            onFailure = {
                WeatherUiState.Failed(
                    it.message ?: "No se pudo consultar el clima."
                )
            }
        )
    }

    // ---------- FOTOS ----------

    // FOTO OCUPACIÓN: guarda la ruta de la imagen mediante Repository.
    fun saveOccupancyPhoto(
        roomId: Int,
        path: String
    ) = viewModelScope.launch(ioDispatcher) {
        repository.saveOccupancyPhoto(roomId, path)
    }

    // FOTO LIMPIEZA: guarda la ruta de la imagen mediante Repository.
    fun saveCleaningPhoto(
        roomId: Int,
        path: String
    ) = viewModelScope.launch(ioDispatcher) {
        repository.saveCleaningPhoto(roomId, path)
    }

    // ---------- APOYO ----------

    // CANCELACIÓN: una corrutina cancelada no es un error para mostrar.
    private fun Result<*>.rethrowIfCancelled() {
        val error: Throwable? = exceptionOrNull()
        if (error is CancellationException) throw error
    }

    // TEXTO: mensaje de un resultado fallido.
    private fun Result<*>.errorText(): String =
        exceptionOrNull()?.message ?: "No se pudo completar la operación."
}

// FACTORY: crea el ViewModel entregándole sus dependencias.
class FittingRoomViewModelFactory(
    private val application: Application,
    private val repository: FittingRoomRepository,
    private val weatherRepository: WeatherRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    // CREATE: instancia el ViewModel solicitado.
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        return FittingRoomViewModel(
            repository = repository,
            weatherRepository = weatherRepository,
            notifier = { room ->
                OccupancyNotifications.notifyLongOccupancy(application, room)
            }
        ) as T
    }
}
