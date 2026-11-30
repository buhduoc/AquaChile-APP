package com.duoc.aquachileapp.domain

import java.time.LocalDateTime

enum class EstadoPuerto {
    ABIERTO,
    CERRADO,
    DESCONOCIDO
}

data class DatosFaenaEft(
    val profundidadMetros: Int? = null,
    val buzoPrincipalId: Long? = null,
    val buzoEmergenciaId: Long? = null,
    val buzoHabilitado: Boolean = false,
    val emergenciaDisponible: Boolean = false,
    val astVigente: Boolean = false,
    val documentoMedicoVigente: Boolean = false,
    val puntajeEscuela: Int? = null,
    val estadoPuerto: EstadoPuerto = EstadoPuerto.DESCONOCIDO,
    val tieneFotoEquipamiento: Boolean = false,
    val ultimaInmersion: LocalDateTime? = null,
    val historialVerificado: Boolean = false
)

data class EvaluacionFaenaEft(
    val bloqueos: List<String>,
    val advertencias: List<String>,
    val rangoProfundidad: String?,
    val proximaDisponibilidad: LocalDateTime?
) {
    val bloqueado: Boolean
        get() = bloqueos.isNotEmpty()

    val resultado: String
        get() = when {
            bloqueado -> "BLOQUEADO"
            advertencias.isNotEmpty() -> "OBSERVADO"
            else -> "APROBADO PARA REVISION"
        }
}

object ReglasEft {

    fun rangoProfundidad(metros: Int?): String? =
        when (metros) {
            in 1..10 -> "1-10 m"
            in 11..20 -> "11-20 m"
            in 21..30 -> "21-30 m"
            in 31..40 -> "31-40 m"
            else -> null
        }

    fun evaluar(
        datos: DatosFaenaEft,
        ahora: LocalDateTime = LocalDateTime.now()
    ): EvaluacionFaenaEft {

        val bloqueos = mutableListOf<String>()
        val advertencias = mutableListOf<String>()

        val rango = rangoProfundidad(datos.profundidadMetros)

        if (rango == null) {
            bloqueos.add("Profundidad invalida o no registrada")
        }

        if ((datos.profundidadMetros ?: 0) > 20 &&
            !datos.tieneFotoEquipamiento) {
            bloqueos.add(
                "Fotografia de equipamiento obligatoria sobre 20 metros"
            )
        }

        if (datos.buzoPrincipalId == null) {
            bloqueos.add("Buzo principal no identificado")
        }

        if (!datos.buzoHabilitado) {
            bloqueos.add("Buzo no habilitado")
        }

        val puntaje = datos.puntajeEscuela

        if (puntaje == null || puntaje !in 70..100) {
            bloqueos.add("Calificacion del buzo insuficiente o invalida")
        } else if (puntaje < 85) {
            advertencias.add("Calificacion del buzo en rango regular")
        }

        if (!datos.astVigente) {
            bloqueos.add("Documento AST no vigente o no presentado")
        }

        if (!datos.documentoMedicoVigente) {
            bloqueos.add("Documentacion medica no vigente")
        }

        if (datos.buzoEmergenciaId == null) {
            bloqueos.add("Debe seleccionar un buzo de emergencia")
        } else if (
            datos.buzoEmergenciaId == datos.buzoPrincipalId
        ) {
            bloqueos.add(
                "El buzo de emergencia debe ser distinto del principal"
            )
        }

        if (!datos.emergenciaDisponible) {
            bloqueos.add("Buzo de emergencia no disponible")
        }

        when (datos.estadoPuerto) {
            EstadoPuerto.CERRADO ->
                bloqueos.add("Puerto cerrado: faena bloqueada")

            EstadoPuerto.DESCONOCIDO ->
                bloqueos.add("Estado del puerto sin verificar")

            EstadoPuerto.ABIERTO -> Unit
        }

        val proximaDisponibilidad =
            datos.ultimaInmersion?.plusHours(24)

        if (!datos.historialVerificado) {
            bloqueos.add("Descanso del buzo sin verificar")
        }

        if (proximaDisponibilidad != null &&
            ahora.isBefore(proximaDisponibilidad)) {
            bloqueos.add("Descanso obligatorio de 24 horas incompleto")
        }

        return EvaluacionFaenaEft(
            bloqueos = bloqueos,
            advertencias = advertencias,
            rangoProfundidad = rango,
            proximaDisponibilidad = proximaDisponibilidad
        )
    }
}