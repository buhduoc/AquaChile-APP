package com.duoc.aquachileapp.domain

import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDateTime

class ReglasEftTest {

    private val ahora = LocalDateTime.of(2026,11,30,12,0)

    private val datos = DatosFaenaEft(
        profundidadMetros = 20,
        buzoPrincipalId = 1L,
        buzoEmergenciaId = 2L,
        buzoHabilitado = true,
        emergenciaDisponible = true,
        astVigente = true,
        documentoMedicoVigente = true,
        puntajeEscuela = 90,
        estadoPuerto = EstadoPuerto.ABIERTO,
        tieneFotoEquipamiento = false,
        ultimaInmersion = ahora.minusHours(25),
        historialVerificado = true
    )

    @Test
    fun faenaValida() {
        assertFalse(ReglasEft.evaluar(datos, ahora).bloqueado)
    }

    @Test
    fun rangosProfundidad() {
        assertEquals("1-10 m", ReglasEft.rangoProfundidad(1))
        assertEquals("1-10 m", ReglasEft.rangoProfundidad(10))
        assertEquals("11-20 m", ReglasEft.rangoProfundidad(11))
        assertEquals("11-20 m", ReglasEft.rangoProfundidad(20))
        assertEquals("21-30 m", ReglasEft.rangoProfundidad(21))
        assertEquals("21-30 m", ReglasEft.rangoProfundidad(30))
        assertEquals("31-40 m", ReglasEft.rangoProfundidad(31))
        assertEquals("31-40 m", ReglasEft.rangoProfundidad(40))
        assertNull(ReglasEft.rangoProfundidad(0))
        assertNull(ReglasEft.rangoProfundidad(41))
        assertNull(ReglasEft.rangoProfundidad(null))
    }

    @Test
    fun fotografiaSobre20Metros() {
        assertFalse(ReglasEft.evaluar(datos, ahora).bloqueado)

        val profunda = datos.copy(profundidadMetros = 21)

        assertTrue(ReglasEft.evaluar(profunda, ahora).bloqueado)

        assertFalse(
            ReglasEft.evaluar(
                profunda.copy(tieneFotoEquipamiento = true),
                ahora
            ).bloqueado
        )
    }

    @Test
    fun buzoPrincipalNoHabilitado() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(buzoHabilitado = false), ahora
        ).bloqueado)
    }

    @Test
    fun buzoPrincipalAusente() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(buzoPrincipalId = null), ahora
        ).bloqueado)
    }

    @Test
    fun emergenciaMismoBuzo() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(buzoEmergenciaId = 1L), ahora
        ).bloqueado)
    }

    @Test
    fun emergenciaAusente() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(buzoEmergenciaId = null), ahora
        ).bloqueado)
    }

    @Test
    fun emergenciaNoDisponible() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(emergenciaDisponible = false), ahora
        ).bloqueado)
    }

    @Test
    fun descansoObligatorio() {
        val reciente = datos.copy(
            ultimaInmersion = ahora.minusHours(23)
        )

        val resultado = ReglasEft.evaluar(reciente, ahora)

        assertTrue(resultado.bloqueado)
        assertEquals(
            ahora.plusHours(1),
            resultado.proximaDisponibilidad
        )

        assertFalse(ReglasEft.evaluar(
            datos.copy(ultimaInmersion = ahora.minusHours(24)),
            ahora
        ).bloqueado)
    }

    @Test
    fun historialSinVerificar() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(historialVerificado = false), ahora
        ).bloqueado)
    }

    @Test
    fun puertoCerrado() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(estadoPuerto = EstadoPuerto.CERRADO),
            ahora
        ).bloqueado)
    }

    @Test
    fun puertoDesconocido() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(estadoPuerto = EstadoPuerto.DESCONOCIDO),
            ahora
        ).bloqueado)
    }

    @Test
    fun documentosObligatorios() {
        assertTrue(ReglasEft.evaluar(
            datos.copy(astVigente = false), ahora
        ).bloqueado)

        assertTrue(ReglasEft.evaluar(
            datos.copy(documentoMedicoVigente = false), ahora
        ).bloqueado)
    }

    @Test
    fun calificacionEscuela() {
        for (puntaje in listOf(null, 69, 101)) {
            assertTrue(ReglasEft.evaluar(
                datos.copy(puntajeEscuela = puntaje), ahora
            ).bloqueado)
        }

        val regular = ReglasEft.evaluar(
            datos.copy(puntajeEscuela = 75), ahora
        )

        assertFalse(regular.bloqueado)
        assertTrue(regular.advertencias.isNotEmpty())
        assertEquals("OBSERVADO", regular.resultado)
    }
}