package com.example.protocampo

import com.example.protocampo.repository.models.Equipo
import com.example.protocampo.repository.models.Protocolo
import com.example.protocampo.repository.remote.toDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pruebas de la conversión Room (entidad local) → DTO (JSON para el microservicio). */
class MapeadoresTest {

    @Test
    fun equipoNuevo_seEnviaSinId() {
        val equipo = Equipo(id = 3, codigo = "TR-002", tipo = "Transformador de poder", marca = "ABB",
            cliente = "Cliente Demo", instalacion = "Patio 220 kV")

        val dto = equipo.toDto()

        assertNull(dto.id) // el id local (3) NO se envía: el servidor asigna el suyo
        assertEquals("TR-002", dto.codigo)
        assertEquals("ABB", dto.marca)
    }

    @Test
    fun equipoSincronizado_usaElIdRemoto() {
        val equipo = Equipo(id = 3, codigo = "TR-002", tipo = "T", marca = "M", cliente = "C",
            instalacion = "I", remoteId = 15)

        assertEquals(15L, equipo.toDto().id)
    }

    @Test
    fun protocolo_usaElIdRemotoDelEquipo() {
        val protocolo = Protocolo(id = 8, equipoId = 3, tipoPrueba = "Tiempo de operación", valorMedido = 42.0,
            unidad = "ms", tensionPruebaKv = 0.0, temperaturaC = 21.0, resultado = "Observado",
            observaciones = "Disparo lento respecto a la anterior", fechaHora = 1L,
            latitud = -33.4, longitud = -70.6, tecnicoNombre = "Técnico Demo")

        val dto = protocolo.toDto(equipoRemoteId = 15)

        assertEquals(15L, dto.equipoId) // id del equipo en el servidor, no el local (3)
        assertNull(dto.id)
        assertEquals("Observado", dto.resultado)
        assertEquals(-33.4, dto.latitud!!, 0.0001)
    }
}
