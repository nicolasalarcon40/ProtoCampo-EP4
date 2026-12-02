package com.example.protocampo.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.protocampo.repository.Clima
import com.example.protocampo.repository.ClimaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la tarjeta de clima (API externa). */
data class ClimaUiState(
    val cargando: Boolean = false,
    val clima: Clima? = null,
    val error: String? = null,
    val usoUbicacionPorDefecto: Boolean = false
)

/**
 * ViewModel de la API externa de clima.
 * El repositorio se recibe por constructor (con un valor por defecto) para poder
 * reemplazarlo por un mock en las pruebas unitarias.
 */
class ClimaViewModel(
    private val repositorio: ClimaRepository = ClimaRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(ClimaUiState())
    val estado: StateFlow<ClimaUiState> = _estado.asStateFlow()

    /** Consulta el clima en la ubicación del GPS; si no hay GPS usa Santiago como referencia. */
    fun consultar(latitud: Double?, longitud: Double?) {
        val sinGps = latitud == null || longitud == null
        val lat = latitud ?: LATITUD_POR_DEFECTO
        val lon = longitud ?: LONGITUD_POR_DEFECTO
        _estado.update { it.copy(cargando = true, error = null, usoUbicacionPorDefecto = sinGps) }

        viewModelScope.launch {
            repositorio.obtenerClima(lat, lon)
                .onSuccess { clima ->
                    _estado.update { it.copy(cargando = false, clima = clima) }
                }
                .onFailure {
                    _estado.update {
                        it.copy(cargando = false, error = "No se pudo obtener el clima. Revisa tu conexión a internet.")
                    }
                }
        }
    }

    companion object {
        // Santiago de Chile
        const val LATITUD_POR_DEFECTO = -33.4489
        const val LONGITUD_POR_DEFECTO = -70.6693
    }
}
