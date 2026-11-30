package com.duoc.aquachileapp.data.Remote

data class BuzoResumenDto(
    val id: Long,
    val nombre: String,
    val habilitado: Boolean,
    val disponibilidad: String? = null,
    val ultimaInmersion: String? = null,
    val proximaDisponibilidad: String? = null,
    val historialVerificado: Boolean = false
)