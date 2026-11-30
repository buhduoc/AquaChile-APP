package com.duoc.aquachileapp.model

val Resultado.textoEft: String
    get() = when (this) {
        Resultado.CUMPLE -> "Aprobado para revision"
        Resultado.OBSERVADO -> "Observado"
        Resultado.REQUIERE_REVISION -> "Bloqueado"
    }