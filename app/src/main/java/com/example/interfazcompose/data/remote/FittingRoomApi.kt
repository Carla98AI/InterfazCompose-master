package com.example.interfazcompose.data.remote

import com.example.interfazcompose.BuildConfig
import com.example.interfazcompose.data.local.RoomUsageEntity
import com.example.interfazcompose.domain.model.FittingRoom
import com.example.interfazcompose.domain.model.RoomStatus
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// ARCHIVO: FittingRoomApi.kt
// FUNCIÓN: describe las rutas del backend Spring Boot (microservicio propio)
// y los datos que viajan en formato JSON.
// CONEXIÓN: FittingRoomRepository.kt usa esta interfaz mediante Retrofit.

//En Rincón Sur, Retrofit permite que nuestra aplicación Android se comunique con el backend
// Spring Boot para consultar, crear, modificar y eliminar probadores e historiales.
//Retrofit no crea tablas, no administra MySQL y no es el servidor. Es el cliente HTTP que realiza las peticiones.

// DTO: probador tal como lo entrega el backend (tabla "probadores").
data class RoomDto(
    val id: Int,              // Identificador del probador.
    val name: String,         // Nombre del probador.
    val status: String,       // Estado recibido como texto.
    val startedAt: Long?,     // Hora de ingreso; admite null.
    val itemCount: Int,       // Cantidad de prendas.
    val category: String?,    // Categoría seleccionada.
    val alertSent: Boolean    // Indica si se envió una alerta.
) {
    // CONVERSIÓN: transforma la respuesta de red en el modelo de la app.
    fun toDomain() = FittingRoom(
        id,
        name,
        runCatching { RoomStatus.valueOf(status) }.getOrDefault(RoomStatus.AVAILABLE),
        startedAt,
        itemCount,
        category.orEmpty(),
        alertSent
    )
}

// DTO: un uso del probador tal como lo entrega el backend (tabla "historial_usos").
data class UsageDto(
    val id: Long,             // Identificador del registro.
    val roomId: Int,          // Probador utilizado.
    val entryTime: Long,      // Hora de entrada en milisegundos.
    val exitTime: Long?,      // Hora de salida; null si sigue en uso.
    val itemCount: Int,       // Cantidad de prendas.
    val category: String?,    // Categoría de las prendas.
    val wasEdited: Boolean    // Indica si el registro fue corregido.
) {
    // CONVERSIÓN: transforma la respuesta de red en la fila que guarda Room.
    fun toEntity() = RoomUsageEntity(
        id = id,
        roomId = roomId,
        entryTime = entryTime,
        exitTime = exitTime,
        itemCount = itemCount,
        category = category.orEmpty(),
        wasEdited = wasEdited
    )
}

// REQUEST: nombre para crear o renombrar un probador.
data class RoomNameRequest(
    val name: String
)

// REQUEST: datos para ocupar un probador.
data class OccupancyRequest(
    val itemCount: Int,   // Cantidad de prendas.
    val category: String, // Categoría de las prendas.
    val startedAt: Long   // Hora de inicio de la atención.
)

// REQUEST: datos para agregar o corregir un registro del historial.
data class UsageRequest(
    val roomId: Int,      // Probador utilizado.
    val entryTime: Long,  // Hora de entrada.
    val exitTime: Long?,  // Hora de salida; null si el uso sigue abierto.
    val itemCount: Int,   // Cantidad de prendas.
    val category: String  // Categoría de las prendas.
)

// API: rutas del backend. Cada función suspend ejecuta una solicitud HTTP.
interface FittingRoomApi {

    // ---------- PROBADORES (CRUD) ----------

    // READ: lista todos los probadores.
    @GET("api/probadores")
    suspend fun getRooms(): List<RoomDto>

    // CREATE: agrega un probador nuevo.
    @POST("api/probadores")
    suspend fun createRoom(
        @Body body: RoomNameRequest
    ): RoomDto

    // UPDATE: cambia el nombre de un probador.
    @PUT("api/probadores/{id}")
    suspend fun renameRoom(
        @Path("id") id: Int,
        @Body body: RoomNameRequest
    ): RoomDto

    // DELETE: elimina un probador junto con su historial.
    @DELETE("api/probadores/{id}")
    suspend fun deleteRoom(
        @Path("id") id: Int
    )

    // ---------- PROBADORES (cambios de estado) ----------

    // OCUPAR: asigna el probador y abre un registro en el historial.
    @PUT("api/probadores/{id}/ocupar")
    suspend fun occupy(
        @Path("id") id: Int,
        @Body body: OccupancyRequest
    ): RoomDto

    // LIBERAR: cierra el registro abierto y deja el probador en limpieza.
    @PUT("api/probadores/{id}/liberar")
    suspend fun release(
        @Path("id") id: Int
    ): RoomDto

    // LIMPIEZA: deja el probador disponible.
    @PUT("api/probadores/{id}/limpieza-completa")
    suspend fun finishCleaning(
        @Path("id") id: Int
    ): RoomDto

    // ALERTA: marca que ya se avisó la ocupación prolongada.
    @PUT("api/probadores/{id}/alerta")
    suspend fun markAlert(
        @Path("id") id: Int
    ): RoomDto

    // ---------- HISTORIAL (CRUD) ----------

    // READ: lista todos los usos registrados.
    @GET("api/historial")
    suspend fun getHistory(): List<UsageDto>

    // CREATE: agrega un uso ya terminado.
    @POST("api/historial")
    suspend fun createUsage(
        @Body body: UsageRequest
    ): UsageDto

    // UPDATE: corrige un registro del historial.
    @PUT("api/historial/{id}")
    suspend fun updateUsage(
        @Path("id") id: Long,
        @Body body: UsageRequest
    ): UsageDto

    // DELETE: elimina un registro del historial.
    @DELETE("api/historial/{id}")
    suspend fun deleteUsage(
        @Path("id") id: Long
    )
}

// PROVIDER: crea una única instancia de Retrofit para el backend propio.
object ApiProvider {

    // BASE URL: viene de build.gradle.kts (propiedad apiBaseUrl).
    // Por defecto es 10.0.2.2:8080, que en el emulador apunta al computador.
    val api: FittingRoomApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FittingRoomApi::class.java)
    }
}
