package com.example.protocampo.repository

import com.example.protocampo.repository.data.EquipoDao
import com.example.protocampo.repository.data.ProtocoloDao
import com.example.protocampo.repository.models.Equipo
import com.example.protocampo.repository.models.Protocolo
import com.example.protocampo.repository.remote.EquipoDto
import com.example.protocampo.repository.remote.EstadoServidorDto
import com.example.protocampo.repository.remote.ProtoCampoApi
import com.example.protocampo.repository.remote.ProtocoloDto
import com.example.protocampo.repository.remote.toDto
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** Resultado de una operación con el microservicio. */
sealed class ResultadoSync {
    /** El servidor respondió OK (2xx). remoteId = id que asignó el servidor. */
    data class Exito(val remoteId: Long?) : ResultadoSync()
    /** No hubo conexión (servidor apagado, sin internet): el dato queda pendiente. */
    data class SinConexion(val mensaje: String) : ResultadoSync()
    /** El servidor respondió con un error (400, 409, 500...). */
    data class Error(val codigo: Int, val mensaje: String) : ResultadoSync()
}

/** Cuántos registros se sincronizaron al presionar "Sincronizar pendientes". */
data class ResumenSync(val exitosos: Int, val fallidos: Int)

/**
 * PERSISTENCIA REMOTA (estrategia híbrida):
 * 1) La app guarda primero en Room (funciona sin internet).
 * 2) Luego este repositorio envía el dato al microservicio con Retrofit.
 * 3) Si el servidor responde OK, se guarda en Room el id remoto (remoteId).
 *    Si no hay conexión, remoteId queda en null = "pendiente de sincronizar".
 *
 * Recibe el ApiService y los DAO por el constructor: así en las pruebas
 * unitarias se reemplazan por objetos falsos (mocks) con MockK.
 */
class SincronizacionRepository(
    private val api: ProtoCampoApi,
    private val equipoDao: EquipoDao,
    private val protocoloDao: ProtocoloDao
) {

    // ------------------------------- Equipos -------------------------------

    /** CREATE (POST) si es nuevo en el servidor o UPDATE (PUT) si ya tiene remoteId. */
    suspend fun sincronizarEquipo(equipo: Equipo): ResultadoSync = ejecutar {
        val remoteId = equipo.remoteId
        val respuesta = if (remoteId == null) {
            api.crearEquipo(equipo.toDto())
        } else {
            api.actualizarEquipo(remoteId, equipo.toDto())
        }
        when {
            respuesta.isSuccessful -> {
                val idServidor = respuesta.body()?.id
                // Se guarda el id del servidor en Room para las próximas actualizaciones
                if (idServidor != null && idServidor != remoteId) {
                    equipoDao.update(equipo.copy(remoteId = idServidor))
                }
                ResultadoSync.Exito(idServidor)
            }
            // Fue borrado en el servidor: se vuelve a crear
            respuesta.code() == 404 && remoteId != null ->
                sincronizarEquipo(equipo.copy(remoteId = null))
            // 409: el código ya existe en el servidor → se vincula con ese registro
            respuesta.code() == 409 -> vincularPorCodigo(equipo)
            else -> ResultadoSync.Error(respuesta.code(), "El servidor respondió ${respuesta.code()}")
        }
    }

    /** DELETE en el servidor. Si nunca se sincronizó (remoteId null) no hay nada que borrar. */
    suspend fun eliminarEquipoRemoto(remoteId: Long?): ResultadoSync {
        if (remoteId == null) return ResultadoSync.Exito(null)
        return ejecutar {
            val respuesta = api.eliminarEquipo(remoteId)
            if (respuesta.isSuccessful || respuesta.code() == 404) ResultadoSync.Exito(remoteId)
            else ResultadoSync.Error(respuesta.code(), "No se pudo eliminar en el servidor")
        }
    }

    /** El equipo ya existía en el servidor (mismo código): se guarda ese id y se actualizan sus datos. */
    private suspend fun vincularPorCodigo(equipo: Equipo): ResultadoSync {
        val existente = api.listarEquipos().body()
            ?.firstOrNull { it.codigo.equals(equipo.codigo, ignoreCase = true) }
            ?: return ResultadoSync.Error(409, "Código repetido en el servidor")
        val vinculado = equipo.copy(remoteId = existente.id)
        equipoDao.update(vinculado)
        return sincronizarEquipo(vinculado)
    }

    // ------------------------------ Protocolos ------------------------------

    /**
     * Un protocolo necesita que su equipo ya exista en el servidor.
     * Si el equipo está pendiente, primero se sincroniza el equipo.
     */
    suspend fun sincronizarProtocolo(protocolo: Protocolo): ResultadoSync = ejecutar {
        val equipo = equipoDao.getById(protocolo.equipoId)
            ?: return@ejecutar ResultadoSync.Error(-1, "El equipo del protocolo no existe")

        val equipoRemoteId: Long = equipo.remoteId ?: run {
            val resultadoEquipo = sincronizarEquipo(equipo)
            (resultadoEquipo as? ResultadoSync.Exito)?.remoteId ?: return@ejecutar resultadoEquipo
        }

        val remoteId = protocolo.remoteId
        val dto = protocolo.toDto(equipoRemoteId)
        val respuesta = if (remoteId == null) {
            api.crearProtocolo(dto)
        } else {
            api.actualizarProtocolo(remoteId, dto)
        }
        when {
            respuesta.isSuccessful -> {
                val idServidor = respuesta.body()?.id
                if (idServidor != null && idServidor != remoteId) {
                    protocoloDao.update(protocolo.copy(remoteId = idServidor))
                }
                ResultadoSync.Exito(idServidor)
            }
            respuesta.code() == 404 && remoteId != null ->
                sincronizarProtocolo(protocolo.copy(remoteId = null))
            else -> ResultadoSync.Error(respuesta.code(), "El servidor respondió ${respuesta.code()}")
        }
    }

    suspend fun eliminarProtocoloRemoto(remoteId: Long?): ResultadoSync {
        if (remoteId == null) return ResultadoSync.Exito(null)
        return ejecutar {
            val respuesta = api.eliminarProtocolo(remoteId)
            if (respuesta.isSuccessful || respuesta.code() == 404) ResultadoSync.Exito(remoteId)
            else ResultadoSync.Error(respuesta.code(), "No se pudo eliminar en el servidor")
        }
    }

    // ------------------------- Pendientes y consultas -------------------------

    /** Envía al servidor todo lo que se guardó sin conexión (remoteId = null). */
    suspend fun sincronizarPendientes(): ResumenSync {
        var exitosos = 0
        var fallidos = 0
        for (equipo in equipoDao.getPendientes()) {
            if (sincronizarEquipo(equipo) is ResultadoSync.Exito) exitosos++ else fallidos++
        }
        for (protocolo in protocoloDao.getPendientes()) {
            if (sincronizarProtocolo(protocolo) is ResultadoSync.Exito) exitosos++ else fallidos++
        }
        return ResumenSync(exitosos, fallidos)
    }

    /** READ (GET) de los datos que tiene el servidor. */
    suspend fun listarEquiposServidor(): Result<List<EquipoDto>> = consultar { api.listarEquipos() }

    suspend fun listarProtocolosServidor(): Result<List<ProtocoloDto>> = consultar { api.listarProtocolos() }

    suspend fun estadoServidor(): Result<EstadoServidorDto> = consultar { api.estado() }

    // ------------------------------- Utilidades -------------------------------

    /** Ejecuta una llamada de red y convierte las excepciones en un ResultadoSync. */
    private suspend fun ejecutar(bloque: suspend () -> ResultadoSync): ResultadoSync =
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e // nunca se "traga" la cancelación de una corrutina
        } catch (e: IOException) {
            ResultadoSync.SinConexion("Sin conexión con el servidor")
        } catch (e: Exception) {
            ResultadoSync.Error(-1, e.message ?: "Error inesperado")
        }

    private suspend fun <T> consultar(llamada: suspend () -> retrofit2.Response<T>): Result<T> =
        try {
            val respuesta = llamada()
            val cuerpo = respuesta.body()
            if (respuesta.isSuccessful && cuerpo != null) Result.success(cuerpo)
            else Result.failure(IllegalStateException("El servidor respondió ${respuesta.code()}"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
