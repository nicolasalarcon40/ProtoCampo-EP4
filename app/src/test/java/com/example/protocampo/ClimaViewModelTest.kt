package com.example.protocampo

import com.example.protocampo.repository.ClimaRepository
import com.example.protocampo.repository.remote.ClimaActualDto
import com.example.protocampo.repository.remote.ClimaApi
import com.example.protocampo.repository.remote.ClimaRespuesta
import com.example.protocampo.viewmodels.ClimaViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas del ViewModel de clima.
 * - Se mockea la API (ClimaApi) con MockK.
 * - Se reemplaza el hilo principal (Dispatchers.Main) por uno de prueba,
 *   porque viewModelScope usa Main y en una prueba unitaria no hay pantalla.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest {

    private val dispatcherPrueba = StandardTestDispatcher()
    private val api: ClimaApi = mockk()
    private lateinit var viewModel: ClimaViewModel

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcherPrueba)
        viewModel = ClimaViewModel(ClimaRepository(api))
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun alInicio_noHayClimaNiError() {
        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertNull(estado.clima)
        assertNull(estado.error)
    }

    @Test
    fun consultarConExito_muestraLaTemperatura() = runTest(dispatcherPrueba) {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns
            Response.success(ClimaRespuesta(ClimaActualDto(temperatura = 18.3, humedad = 55.0)))

        viewModel.consultar(-33.45, -70.66)
        assertTrue(viewModel.estado.value.cargando) // mientras espera la respuesta
        advanceUntilIdle()                           // deja terminar la corrutina

        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertEquals(18.3, estado.clima?.temperatura)
        assertNull(estado.error)
        assertFalse(estado.usoUbicacionPorDefecto)
    }

    @Test
    fun sinGps_usaSantiagoComoReferencia() = runTest(dispatcherPrueba) {
        coEvery { api.climaActual(any(), any(), any(), any()) } returns
            Response.success(ClimaRespuesta(ClimaActualDto(temperatura = 25.0)))

        viewModel.consultar(null, null)
        advanceUntilIdle()

        coVerify {
            api.climaActual(
                ClimaViewModel.LATITUD_POR_DEFECTO, ClimaViewModel.LONGITUD_POR_DEFECTO, any(), any()
            )
        }
        assertTrue(viewModel.estado.value.usoUbicacionPorDefecto)
    }

    @Test
    fun sinInternet_muestraMensajeDeError() = runTest(dispatcherPrueba) {
        coEvery { api.climaActual(any(), any(), any(), any()) } throws IOException("sin red")

        viewModel.consultar(-33.45, -70.66)
        advanceUntilIdle()

        val estado = viewModel.estado.value
        assertFalse(estado.cargando)
        assertNull(estado.clima)
        assertNotNull(estado.error)
    }
}
