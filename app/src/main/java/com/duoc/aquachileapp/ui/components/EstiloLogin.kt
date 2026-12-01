package com.duoc.aquachileapp.ui.components

import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val AzulLogin = Color(0xFF243440)
val RosaError = Color(0xFFFF7A9C)

val FondoLogin = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF496879),
        Color(0xFF344E5D),
        Color(0xFF182A35)
    )
)

val FondoBarra = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF182A35),
        Color(0xFF344E5D),
        Color(0xFF496879)
    )
)

@Composable
fun coloresCampoLogin() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = Color.White,
    unfocusedLabelColor = Color.White,
    focusedIndicatorColor = Color.White,
    unfocusedIndicatorColor = Color.White,
    cursorColor = Color.White
)
