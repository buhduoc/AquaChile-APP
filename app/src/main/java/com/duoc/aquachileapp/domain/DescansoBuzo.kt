package com.duoc.aquachileapp.domain

import java.time.Instant
import java.time.Duration

enum class DisponibilidadBuzo {
    DISPONIBLE,
    EN_DESCANSO,
    SIN_VERIFICAR
}

object DescansoBuzo {

    fun proximaDisponibilidad(
        fechaFin: Instant
    ): Instant {
        return fechaFin.plus(Duration.ofHours(24))
    }

    fun evaluar(
        fechaFin: Instant?,
        historialVerificado: Boolean,
        ahora: Instant = Instant.now()
    ): DisponibilidadBuzo {

        if (!historialVerificado) {
            return DisponibilidadBuzo.SIN_VERIFICAR
        }

        if (fechaFin == null) {
            return DisponibilidadBuzo.DISPONIBLE
        }

        if (fechaFin.isAfter(ahora)) {
            return DisponibilidadBuzo.SIN_VERIFICAR
        }

        return if (
            ahora.isBefore(proximaDisponibilidad(fechaFin))
        ) {
            DisponibilidadBuzo.EN_DESCANSO
        } else {
            DisponibilidadBuzo.DISPONIBLE
        }
    }
}