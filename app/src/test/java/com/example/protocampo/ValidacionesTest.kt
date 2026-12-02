package com.example.protocampo

import com.example.protocampo.repository.models.Protocolo
import com.example.protocampo.viewmodels.ProtocoloViewModel
import com.example.protocampo.viewmodels.Validaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias de la lógica de validación (no necesitan emulador).
 * Ejecutar: clic derecho sobre la clase > Run 'ValidacionesTest'.
 */
class ValidacionesTest {

    @Test
    fun email_valido_y_invalido() {
        assertNull(Validaciones.email("tecnico@induztek.cl"))
        assertNotNull(Validaciones.email(""))
        assertNotNull(Validaciones.email("tecnico.induztek.cl"))
    }

    @Test
    fun codigo_de_equipo() {
        assertNull(Validaciones.codigoEquipo("TR-001"))
        assertNotNull(Validaciones.codigoEquipo("TR001"))
        assertNotNull(Validaciones.codigoEquipo("tr-001"))
    }

    @Test
    fun numero_acepta_coma_decimal_y_valida_rango() {
        assertEquals(12.5, Validaciones.aNumero("12,5")!!, 0.0001)
        assertNull(Validaciones.numeroEnRango("25", "La temperatura", -20.0, 60.0))
        assertNotNull(Validaciones.numeroEnRango("80", "La temperatura", -20.0, 60.0))
        assertNotNull(Validaciones.numeroEnRango("abc", "La temperatura", -20.0, 60.0))
    }

    @Test
    fun observacion_obligatoria_si_no_esta_aprobado() {
        assertNull(Validaciones.observaciones("", "Aprobado"))
        assertNotNull(Validaciones.observaciones("", "Rechazado"))
        assertNull(Validaciones.observaciones("Aislamiento bajo en fase R", "Rechazado"))
    }

    @Test
    fun password_minimo_6_caracteres() {
        assertNull(Validaciones.password("tecnico123"))
        assertNotNull(Validaciones.password(""))
        assertNotNull(Validaciones.password("123"))
    }

    @Test
    fun campo_obligatorio_y_largo_minimo() {
        assertNotNull(Validaciones.obligatorio("", "La marca"))
        assertNotNull(Validaciones.obligatorio("A", "La marca", minimo = 2))
        assertNull(Validaciones.obligatorio("ABB", "La marca", minimo = 2))
    }

    @Test
    fun seleccion_obligatoria() {
        assertNotNull(Validaciones.seleccion("", "el tipo de equipo"))
        assertNotNull(Validaciones.seleccion(null, "el tipo de equipo"))
        assertNull(Validaciones.seleccion("Transformador de poder", "el tipo de equipo"))
    }

    @Test
    fun historial_calcula_variacion_solo_contra_el_mismo_tipo_de_prueba() {
        fun prueba(tipo: String, valor: Double, fecha: Long) = Protocolo(
            equipoId = 1, tipoPrueba = tipo, valorMedido = valor, unidad = "MΩ", tensionPruebaKv = 5.0,
            temperaturaC = 20.0, resultado = "Aprobado", observaciones = "", fechaHora = fecha,
            tecnicoNombre = "Técnico Demo"
        )
        // Lista ordenada de más reciente a más antigua (como la entrega Room)
        val historial = listOf(
            prueba("Resistencia de aislamiento", 1620.0, 3),
            prueba("Tiempo de operación", 42.0, 2),
            prueba("Resistencia de aislamiento", 1850.0, 1)
        )

        val filas = ProtocoloViewModel.calcularVariaciones(historial)

        assertEquals(-12.43, filas[0].variacionPct!!, 0.01) // 1620 vs 1850 (salta el de otro tipo)
        assertNull(filas[1].variacionPct)                   // no hay anterior del mismo tipo
        assertNull(filas[2].variacionPct)                   // primera medición
    }

    @Test
    fun variacion_porcentual_respecto_a_medicion_anterior() {
        assertEquals(-12.43, ProtocoloViewModel.variacion(1620.0, 1850.0)!!, 0.01)
        assertNull(ProtocoloViewModel.variacion(1620.0, null))
    }
}
