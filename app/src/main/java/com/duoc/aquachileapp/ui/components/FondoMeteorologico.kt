package com.duoc.aquachileapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

fun emojiClima(
    codigo: Int?,
    noche: Boolean,
    offline: Boolean
): String = when {
    offline -> "\uD83D\uDCF4"
    codigo == null -> "--"
    codigo == 0 && noche -> "\uD83C\uDF19"
    codigo == 0 -> "\u2600\uFE0F"
    codigo in 1..2 && noche -> "\u2601\uFE0F"
    codigo in 1..2 -> "\u26C5"
    codigo == 3 -> "\u2601\uFE0F"
    codigo in listOf(45, 48) -> "\uD83C\uDF2B\uFE0F"
    codigo in 71..77 || codigo in 85..86 -> "\u2744\uFE0F"
    codigo in 95..99 -> "\u26C8\uFE0F"
    else -> "\uD83C\uDF27\uFE0F"
}

@Composable
fun FondoMeteorologico(
    codigo: Int?,
    noche: Boolean,
    offline: Boolean,
    modifier: Modifier = Modifier
) {
    val lluvia = codigo != null &&
        (codigo in 51..67 || codigo in 80..82 || codigo in 95..99)

    val nieve = codigo != null &&
        (codigo in 71..77 || codigo in 85..86)

    val colores = when {
        offline || codigo == null ->
            listOf(Color(0xFF475569), Color(0xFF64748B))
        lluvia ->
            listOf(Color(0xFF263D50), Color(0xFF70899C))
        nieve ->
            listOf(Color(0xFF536B80), Color(0xFF94AFC4))
        noche ->
            listOf(Color(0xFF14243D), Color(0xFF435778))
        codigo == 0 ->
            listOf(Color(0xFF286C9D), Color(0xFF8BC7E8))
        codigo in 1..2 ->
            listOf(Color(0xFF426D91), Color(0xFF91B9D4))
        else ->
            listOf(Color(0xFF4B4969), Color(0xFF9B94AF))
    }

    Canvas(
        modifier = modifier.background(
            Brush.horizontalGradient(colores)
        )
    ) {
        if (!offline && codigo != null) {

            if (noche && codigo <= 1) {
                repeat(35) { i ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = 1.5f + i % 3,
                        center = Offset(
                            size.width * ((i * 67 % 100) / 100f),
                            size.height * ((i * 29 % 100) / 100f)
                        )
                    )
                }
            }

            if (codigo != 0) {
                repeat(20) { i ->
                    val x = size.width * ((i * 37 % 100) / 100f)
                    val y = size.height * ((i * 23 % 100) / 100f)
                    val radio = size.height * (0.25f + i % 4 * 0.08f)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(x, y),
                            radius = radio
                        ),
                        radius = radio,
                        center = Offset(x, y)
                    )
                }
            }

            if (lluvia) {
                repeat(45) { i ->
                    val x = size.width * ((i * 47 % 100) / 100f)
                    val y = size.height * ((i * 31 % 100) / 100f)

                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(x, y),
                        end = Offset(x - 8f, y + 24f),
                        strokeWidth = 2f
                    )
                }
            }

            if (nieve) {
                repeat(35) { i ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = 2f + i % 4,
                        center = Offset(
                            size.width * ((i * 41 % 100) / 100f),
                            size.height * ((i * 23 % 100) / 100f)
                        )
                    )
                }
            }
        }

        drawRect(Color.Black.copy(alpha = 0.16f))
    }
}