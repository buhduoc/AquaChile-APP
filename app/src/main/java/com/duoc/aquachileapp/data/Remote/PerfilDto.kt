package com.duoc.aquachileapp.data.Remote

import com.duoc.aquachileapp.model.Usuario

data class PerfilDto(
    val id: Long,
    val nombre: String,
    val rol: String,
    val rut: String,
    val correo: String,
    val telefono: String,
    val edad: Int?,
    val pesoKg: Double?,
    val alturaCm: Double?,
    val examenPreocupacionalVigente: Boolean?,
    val testEsfuerzoVigente: Boolean?,
    val puntajeEscuelaCalbuco: Int?
) {
    fun toUsuario() = Usuario(
        id = id,
        nombre = nombre,
        rol = rol,
        rut = rut,
        correo = correo,
        telefono = telefono,
        edad = edad ?: 0,
        pesoKg = pesoKg ?: 0.0,
        alturaCm = alturaCm ?: 0.0,
        examenPreocupacionalVigente =
            examenPreocupacionalVigente ?: false,
        testEsfuerzoVigente =
            testEsfuerzoVigente ?: false,
        puntajeEscuelaCalbuco =
            puntajeEscuelaCalbuco ?: 0
    )
}

data class PerfilEdicionDto(
    val nombre: String,
    val correo: String,
    val telefono: String,
    val edad: Int,
    val pesoKg: Double,
    val alturaCm: Double,
    val examenPreocupacionalVigente: Boolean,
    val testEsfuerzoVigente: Boolean,
    val puntajeEscuelaCalbuco: Int
)