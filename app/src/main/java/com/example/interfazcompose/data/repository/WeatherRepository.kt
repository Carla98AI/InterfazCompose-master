package com.example.interfazcompose.data.repository

import com.example.interfazcompose.data.remote.WeatherApi
import com.example.interfazcompose.domain.model.StoreWeather

// REPOSITORY: obtiene el clima desde la API externa Open-Meteo.
// No guarda nada en Room ni llama al backend propio.
class WeatherRepository(
    private val api: WeatherApi,
    private val latitude: Double = SANTIAGO_LATITUDE,
    private val longitude: Double = SANTIAGO_LONGITUDE
) {

    // CONSULTA: devuelve el clima actual o lanza un error con un mensaje claro.
    suspend fun currentWeather(): StoreWeather {
        val current = try {
            api.getCurrent(latitude, longitude).current
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) throw error
            throw RepositoryException("No se pudo consultar el clima.", error)
        }

        val temperature = current?.temperature
            ?: throw RepositoryException("El servicio de clima no entregó datos.")

        return StoreWeather(
            temperature = temperature,
            feelsLike = current.apparentTemperature ?: temperature,
            windSpeed = current.windSpeed ?: 0.0,
            weatherCode = current.weatherCode ?: -1
        )
    }

    companion object {
        // UBICACIÓN: Santiago de Chile, donde se ubica la tienda del caso.
        const val SANTIAGO_LATITUDE = -33.45
        const val SANTIAGO_LONGITUDE = -70.66
    }
}
