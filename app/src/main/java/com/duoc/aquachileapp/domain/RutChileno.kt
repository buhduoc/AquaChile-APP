package com.duoc.aquachileapp.domain

object RutChileno {

    fun limpiar(valor: String): String {
        return valor.uppercase().filter {
            it in '0'..'9' || it == 'K'
        }
    }

    fun esValido(valor: String): Boolean {
        if (!valor.uppercase().matches(Regex("[0-9.K-]+"))) {
            return false
        }

        val rut = limpiar(valor)

        if (!rut.matches(Regex("[0-9]{7,8}[0-9K]"))) {
            return false
        }

        val cuerpo = rut.dropLast(1)

        if (cuerpo.toLongOrNull() == 0L) {
            return false
        }

        var suma = 0
        var factor = 2

        for (digito in cuerpo.reversed()) {
            suma += digito.digitToInt() * factor
            factor = if (factor == 7) 2 else factor + 1
        }

        val resultado = 11 - suma % 11

        val esperado = when (resultado) {
            11 -> '0'
            10 -> 'K'
            else -> resultado.toString().first()
        }

        return rut.last() == esperado
    }

    fun formatear(valor: String): String {
        val limpio = limpiar(valor)

        val cuerpo = limpio.filter {
            it in '0'..'9'
        }.take(8)

        if (cuerpo.length < 8) {
            return cuerpo
        }

        val dv = limpio.getOrNull(8)
            ?: return cuerpo

        if (limpio.take(8) != cuerpo) {
            return cuerpo
        }

        return cuerpo.substring(0, 2) + "." +
            cuerpo.substring(2, 5) + "." +
            cuerpo.substring(5, 8) + "-" + dv
    }
}