package com.example.protocampo

import com.example.protocampo.repository.ResultadoSync
import com.example.protocampo.repository.ResumenSync
import com.example.protocampo.repository.SincronizacionRepository
import com.example.protocampo.repository.data.EquipoDao
import com.example.protocampo.repository.data.ProtocoloDao
import com.example.protocampo.repository.models.Equipo
import com.example.protocampo.repository.models.Protocolo
import com.example.protocampo.repository.remote.EquipoDto
import com.example.protocampo.repository.remote.ProtoCampoApi
import com.example.protocampo.repository.remote.ProtocoloDto
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas de la PERSISTENCIA REMOTA (app ↔ microservicio).
 * Se MOCKEAN (simulan con MockK) el ApiService de Retrofit y los DAO de Room:
 * así se prueba la lógica sin servidor, sin internet y sin emulador.
 */
class SincronizacionRepositoryTest {

    private lateinit var api: ProtoCampoApi
    private lateinit var equipoDao: EquipoDao
    private lateinit var protocoloDao: ProtocoloDao
    private lateinit var repositorio: SincronizacionRepository

    private val equipoLocal = Equipo(
        id = 1, codigo = "TR-001", tipo = "Transformador de poder", marca = "Siemens",
        cliente = "Minera Ficticia S.A.", instalacion = "S/E Norte"
    )

    private val protocoloLocal = Protocolo(
        id = 5, equipoId = 1, tipoPrueba = "Resistencia de aislamiento", valorMedido = 1500.0,
        unidad = "MΩ", tensionPruebaKv = 5.0, temperaturaC = 22.0, resultado = "Aprobado",
        observaciones = "Sin novedades", fechaHora = 1_700_000_000_000, tecnicoNombre = "Técnico Demo"
    )

    private fun equipoServidor(id: Long, codigo: String = "TR-001") = EquipoDto(
        id = id, codigo = codigo, tipo = "Transformador de poder", marca = "Siemens",
        cliente = "Minera Ficticia S.A.", instalacion = "S/E Norte"
    )

    private fun protocoloServidor(id: Long, equipoId: Long) = ProtocoloDto(
        id = id, equipoId = equipoId, tipoPrueba = "Resistencia de aislamiento", valorMedido = 1500.0,
        unidad = "MΩ", tensionPruebaKv = 5.0, temperaturaC = 22.0, resultado = "Aprobado",
        observaciones = "Sin novedades", fechaHora = 1_700_000_000_000, tecnicoNombre = "Técnico Demo"
    )

    private fun <T> errorHttp(codigo: Int): Response<T> =
        Response.error(codigo, "{\"error\":\"x\"}".toResponseBody("application/json".toMediaType()))

    @Before
    fun preparar() {
        api = mockk()
        equipoDao = mockk()
        protocoloDao = mockk()
        coEvery { equipoDao.update(any()) } just Runs
        coEvery { protocoloDao.update(any()) } just Runs
        repositorio = SincronizacionRepository(api, equipoDao, protocoloDao)
    }

    // ------------------------------- Equipos -------------------------------

    @Test
    fun equipoNuevo_seCreaConPost_yGuardaElIdRemoto() = runTest {
        coEvery { api.crearEquipo(any()) } returns Response.success(equipoServidor(id = 10))

        val resultado = repositorio.sincronizarEquipo(equipoLocal)

        assertEquals(ResultadoSync.Exito(10L), resultado)
        coVerify { api.crearEquipo(match { it.codigo == "TR-001" && it.id == null }) }
        coVerify { equipoDao.update(equipoLocal.copy(remoteId = 10L)) }
    }

    @Test
    fun equipoYaSincronizado_seActualizaConPut() = runTest {
        val sincronizado = equipoLocal.copy(remoteId = 10)
        coEvery { api.actualizarEquipo(10, any()) } returns Response.success(equipoServidor(id = 10))

        val resultado = repositorio.sincronizarEquipo(sincronizado)

        assertEquals(ResultadoSync.Exito(10L), resultado)
        coVerify(exactly = 0) { api.crearEquipo(any()) }
        coVerify(exactly = 0) { equipoDao.update(any()) } // el id remoto no cambió
    }

    @Test
    fun sinConexion_quedaPendiente_yNoModificaRoom() = runTest {
        coEvery { api.crearEquipo(any()) } throws IOException("Servidor apagado")

        val resultado = repositorio.sincronizarEquipo(equipoLocal)

        assertTrue(resultado is ResultadoSync.SinConexion)
        coVerify(exactly = 0) { equipoDao.update(any()) }
    }

    @Test
    fun errorDelServidor_devuelveElCodigoHttp() = runTest {
        coEvery { api.crearEquipo(any()) } returns errorHttp(400)

        val resultado = repositorio.sincronizarEquipo(equipoLocal)

        assertEquals(400, (resultado as ResultadoSync.Error).codigo)
    }

    @Test
    fun codigoRepetidoEnServidor_409_seVinculaConElEquipoExistente() = runTest {
        coEvery { api.crearEquipo(any()) } returns errorHttp(409)
        coEvery { api.listarEquipos() } returns Response.success(listOf(equipoServidor(id = 7)))
        coEvery { api.actualizarEquipo(7, any()) } returns Response.success(equipoServidor(id = 7))

        val resultado = repositorio.sincronizarEquipo(equipoLocal)

        assertEquals(ResultadoSync.Exito(7L), resultado)
        coVerify(exactly = 1) { equipoDao.update(equipoLocal.copy(remoteId = 7L)) }
    }

    @Test
    fun eliminarEquipoNuncaSincronizado_noLlamaAlServidor() = runTest {
        val resultado = repositorio.eliminarEquipoRemoto(null)

        assertEquals(ResultadoSync.Exito(null), resultado)
        coVerify(exactly = 0) { api.eliminarEquipo(any()) }
    }

    @Test
    fun eliminarEquipoSincronizado_llamaADelete() = runTest {
        coEvery { api.eliminarEquipo(10) } returns Response.success(Unit)

        val resultado = repositorio.eliminarEquipoRemoto(10)

        assertEquals(ResultadoSync.Exito(10L), resultado)
        coVerify { api.eliminarEquipo(10) }
    }

    // ------------------------------ Protocolos ------------------------------

    @Test
    fun protocoloConEquipoPendiente_primeroSincronizaElEquipo() = runTest {
        coEvery { equipoDao.getById(1) } returns equipoLocal // equipo sin remoteId
        coEvery { api.crearEquipo(any()) } returns Response.success(equipoServidor(id = 10))
        coEvery { api.crearProtocolo(any()) } returns Response.success(protocoloServidor(id = 20, equipoId = 10))

        val resultado = repositorio.sincronizarProtocolo(protocoloLocal)

        assertEquals(ResultadoSync.Exito(20L), resultado)
        // El protocolo se envía con el id del equipo EN EL SERVIDOR (10), no el id local (1)
        coVerify { api.crearProtocolo(match { it.equipoId == 10L }) }
        coVerify { protocoloDao.update(protocoloLocal.copy(remoteId = 20L)) }
    }

    @Test
    fun protocoloConEquipoInexistente_devuelveError() = runTest {
        coEvery { equipoDao.getById(1) } returns null

        val resultado = repositorio.sincronizarProtocolo(protocoloLocal)

        assertTrue(resultado is ResultadoSync.Error)
        coVerify(exactly = 0) { api.crearProtocolo(any()) }
    }

    @Test
    fun protocoloYaSincronizado_seActualizaConPut() = runTest {
        coEvery { equipoDao.getById(1) } returns equipoLocal.copy(remoteId = 10)
        coEvery { api.actualizarProtocolo(20, any()) } returns Response.success(protocoloServidor(id = 20, equipoId = 10))

        val resultado = repositorio.sincronizarProtocolo(protocoloLocal.copy(remoteId = 20))

        assertEquals(ResultadoSync.Exito(20L), resultado)
        coVerify(exactly = 0) { api.crearProtocolo(any()) }
    }

    @Test
    fun eliminarProtocoloSincronizado_llamaADelete() = runTest {
        coEvery { api.eliminarProtocolo(20) } returns Response.success(Unit)

        assertEquals(ResultadoSync.Exito(20L), repositorio.eliminarProtocoloRemoto(20))
        coVerify { api.eliminarProtocolo(20) }
    }

    // ------------------------------ Pendientes ------------------------------

    @Test
    fun sincronizarPendientes_cuentaExitososYFallidos() = runTest {
        val otroEquipo = equipoLocal.copy(id = 2, codigo = "RP-014")
        coEvery { equipoDao.getPendientes() } returns listOf(equipoLocal, otroEquipo)
        coEvery { protocoloDao.getPendientes() } returns emptyList()
        coEvery { api.crearEquipo(match { it.codigo == "TR-001" }) } returns Response.success(equipoServidor(id = 10))
        coEvery { api.crearEquipo(match { it.codigo == "RP-014" }) } throws IOException("sin red")

        val resumen = repositorio.sincronizarPendientes()

        assertEquals(ResumenSync(exitosos = 1, fallidos = 1), resumen)
    }

    @Test
    fun listarEquiposServidor_devuelveLaListaDelServidor() = runTest {
        coEvery { api.listarEquipos() } returns Response.success(listOf(equipoServidor(1), equipoServidor(2, "RP-014")))

        val resultado = repositorio.listarEquiposServidor()

        assertEquals(2, resultado.getOrNull()?.size)
    }

    @Test
    fun listarEquiposServidor_sinConexion_devuelveFallo() = runTest {
        coEvery { api.listarEquipos() } throws IOException("sin red")

        assertTrue(repositorio.listarEquiposServidor().isFailure)
    }
}
