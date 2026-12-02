package com.example.protocampo.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.protocampo.repository.SincronizacionRepository
import com.example.protocampo.repository.data.AppDatabase
import com.example.protocampo.repository.remote.EquipoDto
import com.example.protocampo.repository.remote.ProtocoloDto
import com.example.protocampo.repository.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la pantalla "Servidor" (datos que tiene el microservicio). */
data class ServidorUiState(
    val cargando: Boolean = false,
    val conectado: Boolean? = null,  // null = aún no se consulta
    val equipos: List<EquipoDto> = emptyList(),
    val protocolos: List<ProtocoloDto> = emptyList(),
    val mensaje: String? = null
)

class ServidorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val sincronizacion = SincronizacionRepository(
        RetrofitClient.protoCampoApi, db.equipoDao(), db.protocoloDao()
    )

    val urlServidor: String = RetrofitClient.BASE_URL_API

    /** Cantidad de registros guardados en el teléfono que aún no llegan al servidor. */
    val pendientes: StateFlow<Int> = combine(
        db.equipoDao().contarPendientes(),
        db.protocoloDao().contarPendientes()
    ) { equipos, protocolos -> equipos + protocolos }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _estado = MutableStateFlow(ServidorUiState())
    val estado: StateFlow<ServidorUiState> = _estado.asStateFlow()

    /** READ: trae desde el microservicio los equipos y protocolos guardados allá. */
    fun cargarDatosServidor() {
        _estado.update { it.copy(cargando = true) }
        viewModelScope.launch {
            val equipos = sincronizacion.listarEquiposServidor()
            val protocolos = sincronizacion.listarProtocolosServidor()
            if (equipos.isSuccess && protocolos.isSuccess) {
                _estado.update {
                    it.copy(
                        cargando = false,
                        conectado = true,
                        equipos = equipos.getOrDefault(emptyList()),
                        protocolos = protocolos.getOrDefault(emptyList())
                    )
                }
            } else {
                _estado.update {
                    it.copy(
                        cargando = false,
                        conectado = false,
                        mensaje = "No se pudo conectar con el microservicio. ¿Está corriendo Spring Boot?"
                    )
                }
            }
        }
    }

    /** Envía al servidor lo que se guardó sin conexión y luego recarga la lista. */
    fun sincronizarPendientes() {
        _estado.update { it.copy(cargando = true, mensaje = null) }
        viewModelScope.launch {
            val resumen = sincronizacion.sincronizarPendientes()
            _estado.update {
                it.copy(mensaje = "Sincronizados: ${resumen.exitosos} · Con error: ${resumen.fallidos}")
            }
            cargarDatosServidor()
        }
    }
}
