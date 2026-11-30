package com.duoc.aquachileapp.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.duoc.aquachileapp.model.PreChequeo
import com.duoc.aquachileapp.model.EvidenciaEquipo
import java.io.File
import java.io.FileOutputStream

object GeneradorPdf {

    fun generar(
        context: Context,
        registro: PreChequeo,
        estadoSync: String?,
        evidencias: List<EvidenciaEquipo>
    ): File {

        val documento = PdfDocument()
        val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
        val azul = Color.rgb(21, 59, 96)
        val gris = Color.rgb(71, 85, 105)
        val rojo = Color.rgb(185, 28, 28)

        var numeroPagina = 0
        var y = 0f
        lateinit var pagina: PdfDocument.Page

        fun nuevaPagina() {

            numeroPagina++

            pagina = documento.startPage(
                PdfDocument.PageInfo.Builder(
                    595, 842, numeroPagina
                ).create()
            )

            pintura.color = azul

            pagina.canvas.drawRect(
                0f, 0f, 595f, 88f, pintura
            )

            pintura.color = Color.WHITE
            pintura.textSize = 25f
            pintura.typeface = Typeface.DEFAULT_BOLD

            pagina.canvas.drawText(
                "AquaChile | AquaCheck", 36f, 37f, pintura
            )

            pintura.textSize = 12f
            pintura.typeface = Typeface.DEFAULT

            pagina.canvas.drawText(
                "INFORME PREVENTIVO DE PRE-CHEQUEO",
                36f, 62f, pintura
            )

            y = 116f
        }

        fun cerrarPagina() {

            pintura.color = gris
            pintura.textSize = 9f
            pintura.typeface = Typeface.DEFAULT

            pagina.canvas.drawText(
                "Prototipo academico - No autoriza una inmersion",
                36f, 810f, pintura
            )

            pagina.canvas.drawText(
                "Pagina $numeroPagina",
                495f, 810f, pintura
            )

            documento.finishPage(pagina)
        }

        fun espacio(alto: Float) {

            if (y + alto > 780f) {
                cerrarPagina()
                nuevaPagina()
            }
        }

        fun linea(
            texto: String,
            negrita: Boolean = false,
            color: Int = Color.BLACK
        ) {

            val contenido = texto.replace("\r", " ")

            contenido.split("\n").forEach { parrafo ->

                var restante = parrafo

                if (restante.isEmpty()) {
                    espacio(17f)
                    y += 17f
                }

                while (restante.isNotEmpty()) {

                    espacio(17f)

                    pintura.color = color
                    pintura.textSize = 11f
                    pintura.typeface =
                        if (negrita) Typeface.DEFAULT_BOLD
                        else Typeface.DEFAULT

                    val cantidad = pintura.breakText(
                        restante, true, 523f, null
                    ).coerceAtLeast(1)

                    val fragmento = restante.take(cantidad)

                    pagina.canvas.drawText(
                        fragmento, 36f, y, pintura
                    )

                    restante = restante.drop(cantidad)
                    y += 17f
                }
            }
        }

        fun seccion(titulo: String) {

            espacio(45f)
            y += 12f

            pintura.color = azul
            pintura.textSize = 14f
            pintura.typeface = Typeface.DEFAULT_BOLD

            pagina.canvas.drawText(
                titulo, 36f, y, pintura
            )

            y += 8f

            pintura.color = Color.rgb(203, 213, 225)

            pagina.canvas.drawLine(
                36f, y, 559f, y, pintura
            )

            y += 19f
        }

        fun siNo(valor: Boolean?): String = when (valor) {
            true -> "Si"
            false -> "No"
            null -> "Sin registrar"
        }

        fun imagen(ruta: String, descripcion: String) {

            linea(descripcion, true)

            val bitmap = cargarImagenLocal(context, ruta)

            if (bitmap == null) {
                linea(
                    "Archivo no disponible localmente.",
                    color = gris
                )
                return
            }

            try {

                val escala = minOf(
                    480f / bitmap.width,
                    240f / bitmap.height
                )

                val ancho = bitmap.width * escala
                val alto = bitmap.height * escala

                espacio(alto + 22f)

                pagina.canvas.drawBitmap(
                    bitmap,
                    null,
                    RectF(36f, y, 36f + ancho, y + alto),
                    null
                )

                y += alto + 18f

            } finally {
                bitmap.recycle()
            }
        }

        try {

            nuevaPagina()

            seccion("01. Identificacion de la faena")

            linea("Registro local: ${registro.id}")
            linea("Centro: ${registro.centro}")
            linea("Fecha y hora: ${registro.fecha}")
            linea("Buzo: ${registro.buzo}")
            linea("Supervisor: ${registro.supervisor}")
            linea("Registrado por: ${registro.creadorNombre ?: "Sin identificar"}")

            linea(
                "Profundidad: " +
                    (registro.profundidadMetros?.let {
                        "$it metros"
                    } ?: "Sin registrar")
            )

            linea(
                "ID buzo principal: " +
                    (registro.buzoPrincipalId ?: "Sin registrar")
            )

            linea(
                "ID buzo emergencia: " +
                    (registro.buzoEmergenciaId ?: "Sin registrar")
            )

            linea(
                "Estado simulado del puerto: " +
                    (registro.estadoPuerto ?: "Sin registrar")
            )

            seccion("02. Acreditaciones y descanso")

            linea("Buzo habilitado: ${siNo(registro.buzoHabilitado)}")
            linea("Emergencia disponible: ${siNo(registro.emergenciaDisponible)}")
            linea("Documento AST vigente: ${siNo(registro.astVigente)}")

            linea(
                "Examen preocupacional vigente: " +
                    siNo(registro.examenPreocupacionalVigente)
            )

            linea(
                "Test de esfuerzo vigente: " +
                    siNo(registro.testEsfuerzoVigente)
            )

            linea(
                "Escuela de Buceo Calbuco: " +
                    "${registro.puntajeEscuelaCalbuco}/100"
            )

            linea(
                "Historial simulado verificado: " +
                    siNo(registro.historialVerificado)
            )

            linea(
                "Ultima inmersion: " +
                    (registro.ultimaInmersion
                        ?.takeIf { it.isNotBlank() }
                        ?: "Sin fecha registrada")
            )

            registro.ultimaInmersion?.let { ultima ->

                runCatching {

                    val formato =
                        java.time.format.DateTimeFormatter
                            .ofPattern("dd-MM-uuuu HH:mm")
                            .withResolverStyle(
                                java.time.format.ResolverStyle.STRICT
                            )

                    java.time.LocalDateTime
                        .parse(ultima, formato)
                        .plusHours(24)
                        .format(formato)

                }.getOrNull()?.let {
                    linea("Proxima disponibilidad calculada: $it")
                }
            }

            seccion("03. Checklist de seguridad")

            registro.items.forEachIndexed { indice, item ->

                linea(
                    "${indice + 1}. ${item.nombre}: ${item.estado.texto}",
                    true
                )

                linea("Critico: ${siNo(item.critico)}")

                if (item.observacion.isNotBlank()) {
                    linea("Observacion: ${item.observacion}")
                }

                item.fotos.forEachIndexed { i, ruta ->
                    imagen(ruta, "Evidencia del item ${i + 1}")
                }

                y += 5f
            }

            seccion("04. Salud - Datos ficticios")

            linea("Edad: ${registro.edad}")
            linea("Peso: ${registro.pesoKg} kg")
            linea("Altura: ${registro.alturaCm} cm")
            linea("IMC: ${registro.validacion.imc}")

            linea(
                "Presion arterial: " +
                    "${registro.sistolica}/${registro.diastolica}"
            )

            linea("Saturacion: ${registro.saturacion}%")

            if (registro.alertas.isEmpty()) {
                linea("Sin alertas de salud registradas")
            } else {
                registro.alertas.forEach {
                    linea("- $it", color = rojo)
                }
            }

            seccion("05. Evidencias de equipos")

            if (evidencias.isEmpty()) {
                linea("Sin evidencias disponibles")
            }

            evidencias.forEach { evidencia ->

                linea(evidencia.nombreEquipo, true)

                linea(
                    "Responsable: " +
                        (evidencia.responsable ?: "Sin registrar")
                )

                linea(
                    "Fecha: " +
                        (evidencia.fechaHora ?: "Sin registrar")
                )

                val ruta = evidencia.uriFotoActual

                if (ruta.isNullOrBlank()) {
                    linea("Sin fotografia registrada", color = rojo)
                } else {
                    imagen(ruta, "Fotografia del equipo")
                }

                y += 8f
            }

            seccion("06. Evidencias generales")

            if (registro.fotos.isEmpty()) {
                linea("Sin archivos adjuntos")
            }

            registro.fotos.forEachIndexed { indice, ruta ->
                imagen(ruta, "Archivo adjunto ${indice + 1}")
            }

            seccion("07. Resultado preventivo")

            val sincronizado = estadoSync == "SINCRONIZADO"

            linea(
                if (sincronizado)
                    "Registro sincronizado"
                else
                    "PENDIENTE DE SINCRONIZAR",
                true,
                if (sincronizado) azul else rojo
            )

            val resultado = when (registro.resultado) {
                com.duoc.aquachileapp.model.Resultado.CUMPLE ->
                    "APROBADO PARA REVISION"

                com.duoc.aquachileapp.model.Resultado.OBSERVADO ->
                    "OBSERVADO"

                com.duoc.aquachileapp.model.Resultado.REQUIERE_REVISION ->
                    "BLOQUEADO"
            }

            if (registro.resultadoEft.isNullOrBlank()) {
                linea("Registro sin evaluacion EFT original confirmada")
            }

            if (!sincronizado) {
                linea("Pendiente de revision y sincronizacion")
            }


            linea("Resultado: $resultado", true)

            registro.validacion.motivosBloqueo.forEach {
                linea("Bloqueo: $it", color = rojo)
            }

            registro.validacion.advertencias.forEach {
                linea("Advertencia: $it")
            }

            linea("Observaciones generales:", true)

            linea(
                registro.observaciones.ifBlank {
                    "Sin observaciones"
                }
            )

            linea(
                "Datos simulados para evaluacion academica. " +
                    "Este informe no constituye una autorizacion " +
                    "definitiva de zarpe ni de buceo.",
                true,
                gris
            )

            cerrarPagina()

            val carpeta = File(
                context.cacheDir, "reportes"
            ).apply { mkdirs() }

            val archivo = File(
                carpeta,
                "AquaCheck_${registro.id}_${System.currentTimeMillis()}.pdf"
            )

            FileOutputStream(archivo).use {
                documento.writeTo(it)
            }

            return archivo

        } finally {
            documento.close()
        }
    }

    private fun cargarImagenLocal(
        context: Context,
        ruta: String
    ): Bitmap? = runCatching {

        val uri = Uri.parse(ruta)

        if (uri.scheme !in listOf("content", "file")) {
            return null
        }

        val limites = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, limites)
        }

        if (limites.outWidth <= 0 || limites.outHeight <= 0) {
            return null
        }

        var muestra = 1

        while (
            limites.outWidth / muestra > 1200 ||
            limites.outHeight / muestra > 1200
        ) {
            muestra *= 2
        }

        val opciones = BitmapFactory.Options().apply {
            inSampleSize = muestra
        }

        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opciones)
        }

    }.getOrNull()
}