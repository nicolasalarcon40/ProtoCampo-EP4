package com.example.protocampo

import com.example.protocampo.repository.ClimaRepository
import com.example.protocampo.repository.remote.ClimaActualDto
import com.example.protocampo.repository.remote.ClimaApi
import com.example.protocampo.repository.remote.ClimaRespuesta
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas del consumo de la API EXTERNA de clima (Open-Meteo).
 * Se mockea ClimaApi (Retrofit) para no depender de internet.
 */
class ClimaRepositoryTest {

    private val api: ClimaApi = mockk()
    private val repositorio = ClimaRepository(api)

    @Test
    fun respuestaOk_devuelveElClima() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns Response.success(
            ClimaRespuesta(ClimaActualDto(time = "2026-12-02T13:00", temperatura = 24.5, humedad = 40.0, viento = 12.0))
        )

        val clima = repositorio.obtenerClima(-33.45, -70.66).getOrNull()

        assertEquals(24.5, clima?.temperatura)
        assertEquals(40.0, clima?.humedad)
        assertEquals(12.0, clima?.viento)
    }

    @Test
    fun enviaLasCoordenadasYLasVariablesCorrectas() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns Response.success(
            ClimaRespuesta(ClimaActualDto(temperatura = 20.0))
        )

        repositorio.obtenerClima(-23.65, -70.39)

        coVerify { api.climaActual(-23.65, -70.39, ClimaRepository.VARIABLES, "auto") }
    }

    @Test
    fun errorHttp_devuelveFallo() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns
            Response.error(500, "error".toResponseBody("text/plain".toMediaType()))

        assertTrue(repositorio.obtenerClima(0.0, 0.0).isFailure)
    }

    @Test
    fun respuestaSinTemperatura_devuelveFallo() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns Response.success(ClimaRespuesta(current = null))

        assertTrue(repositorio.obtenerClima(0.0, 0.0).isFailure)
    }

    @Test
    fun sinInternet_devuelveFallo() = runTest {
        coEvery { api.climaActual(any(), any(), any(), any()) } throws IOException("sin red")

        assertTrue(repositorio.obtenerClima(0.0, 0.0).isFailure)
    }
}
