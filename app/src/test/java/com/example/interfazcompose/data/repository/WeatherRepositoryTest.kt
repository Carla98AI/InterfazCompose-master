package com.example.interfazcompose.data.repository

import com.example.interfazcompose.data.remote.CurrentWeatherDto
import com.example.interfazcompose.data.remote.WeatherApi
import com.example.interfazcompose.data.remote.WeatherResponse
import com.example.interfazcompose.domain.model.StoreWeather
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

// PRUEBAS UNITARIAS del consumo de la API externa (Open-Meteo).
class WeatherRepositoryTest {

    private val api: WeatherApi = mockk()
    private val repository = WeatherRepository(api)

    @Test
    fun `convierte la respuesta de la API en el clima de la tienda`() = runTest {
        coEvery { api.getCurrent(any(), any(), any(), any()) } returns
            WeatherResponse(CurrentWeatherDto(19.9, 21.5, 0, 2.2))

        val weather = repository.currentWeather()

        assertEquals(StoreWeather(19.9, 21.5, 2.2, 0), weather)
        coVerify {
            api.getCurrent(
                WeatherRepository.SANTIAGO_LATITUDE,
                WeatherRepository.SANTIAGO_LONGITUDE,
                any(),
                any()
            )
        }
    }

    @Test
    fun `completa los datos opcionales que la API no envia`() = runTest {
        coEvery { api.getCurrent(any(), any(), any(), any()) } returns
            WeatherResponse(CurrentWeatherDto(15.0, null, null, null))

        val weather = repository.currentWeather()

        assertEquals(StoreWeather(15.0, 15.0, 0.0, -1), weather)
    }

    @Test
    fun `falla con un mensaje claro si la API no entrega temperatura`() = runTest {
        coEvery { api.getCurrent(any(), any(), any(), any()) } returns WeatherResponse(null)

        try {
            repository.currentWeather()
            fail("Se esperaba RepositoryException")
        } catch (error: RepositoryException) {
            assertEquals("El servicio de clima no entregó datos.", error.message)
        }
    }

    @Test
    fun `falla con un mensaje claro si no hay conexion`() = runTest {
        coEvery { api.getCurrent(any(), any(), any(), any()) } throws IOException("sin red")

        try {
            repository.currentWeather()
            fail("Se esperaba RepositoryException")
        } catch (error: RepositoryException) {
            assertEquals("No se pudo consultar el clima.", error.message)
            assertTrue(error.cause is IOException)
        }
    }

    @Test
    fun `una cancelacion no se convierte en error de clima`() = runTest {
        coEvery { api.getCurrent(any(), any(), any(), any()) } throws CancellationException("cancelada")

        try {
            repository.currentWeather()
            fail("Se esperaba CancellationException")
        } catch (error: CancellationException) {
            assertEquals("cancelada", error.message)
        }
    }
}
