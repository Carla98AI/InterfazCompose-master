package com.example.interfazcompose.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// ARCHIVO: WeatherApi.kt
// FUNCIÓN: consume la API externa Open-Meteo (https://open-meteo.com),
// que entrega el clima actual sin necesidad de clave.
// CONEXIÓN: WeatherRepository.kt. Usa su propio Retrofit y su propia URL,
// así que no interfiere con el backend ni con los datos locales.

// DTO: respuesta de GET /v1/forecast.
data class WeatherResponse(
    val current: CurrentWeatherDto?
)

// DTO: bloque "current" de la respuesta.
data class CurrentWeatherDto(
    @SerializedName("temperature_2m")
    val temperature: Double?,        // Temperatura en °C.
    @SerializedName("apparent_temperature")
    val apparentTemperature: Double?, // Sensación térmica en °C.
    @SerializedName("weather_code")
    val weatherCode: Int?,           // Código WMO del estado del tiempo.
    @SerializedName("wind_speed_10m")
    val windSpeed: Double?           // Viento en km/h.
)

// API EXTERNA: una sola ruta de lectura.
interface WeatherApi {

    @GET("v1/forecast")
    suspend fun getCurrent(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,apparent_temperature,weather_code,wind_speed_10m",
        @Query("timezone") timezone: String = "America/Santiago"
    ): WeatherResponse
}

// PROVIDER: Retrofit separado para la API externa.
object WeatherProvider {

    private const val BASE_URL = "https://api.open-meteo.com/"

    val api: WeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApi::class.java)
    }
}
