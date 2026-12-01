package com.duoc.aquachileapp.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.duoc.aquachileapp.R
import com.duoc.aquachileapp.domain.RutChileno
import com.duoc.aquachileapp.ui.components.AzulLogin
import com.duoc.aquachileapp.ui.components.FondoLogin
import com.duoc.aquachileapp.viewmodel.CuentasViewModel

@Composable
fun RegistroScreen(
    cuentas: CuentasViewModel,
    onVolver: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var usuario by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var rut by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }

    var error by remember { mutableStateOf<String?>(null) }
    var enviado by remember { mutableStateOf(false) }
    var enviando by remember { mutableStateOf(false) }

    val rutValido: Boolean = RutChileno.esValido(rut)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoLogin)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center
) {
    Image(
        painter = painterResource(R.drawable.aquachile_logo),
        contentDescription = "Logo AquaChile",
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(65.dp)
            .clip(RoundedCornerShape(6.dp))
    )

    Spacer(Modifier.width(12.dp))

    Column {
        Text(
            text = "AquaChile APP",
            color = AzulLogin,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (enviado) "Solicitud enviada" else "Crear cuenta",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF64748B)
        )
    }
}
if (enviado) {
                        Text(
                            "Tu cuenta fue registrada correctamente.",
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Un supervisor debe aprobar tu cuenta antes de ingresar."
                        )

                        Button(
                            onClick = onVolver,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AzulLogin
                            )
                        ) {
                            Text("Volver al inicio de sesion")
                        }
                    } else {

                        Text(
                            "Completa tus datos para solicitar acceso",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF64748B)
                        )

                        CampoRegistro(
                            nombre,
                            { nombre = it; error = null },
                            "Nombre completo"
                        )

                        CampoRegistro(
                            usuario,
                            { usuario = it; error = null },
                            "Nombre de usuario"
                        )

                        OutlinedTextField(
                            value = rut,
                            onValueChange = {
                                rut = if (
    it.length < rut.length &&
    RutChileno.limpiar(it) == RutChileno.limpiar(rut)
) {
    RutChileno.limpiar(it).dropLast(1)
} else {
    RutChileno.formatear(it)
}
                                error = null
                            },
                            label = { Text("RUT chileno") },
                            placeholder = { Text("12.345.678-5") },
                            singleLine = true,
                            isError = rut.length >= 11 && !rutValido,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            supportingText = {
                                if (rut.isNotBlank()) {
                                    Text(
                                        if (rutValido) "RUT valido"
                                        else "RUT incompleto o invalido",
                                        color = if (rutValido)
                                            Color(0xFF047857)
                                        else Color(0xFF64748B)
                                    )
                                }
                            }
                        )

                        OutlinedTextField(
                            value = clave,
                            onValueChange = {
                                clave = it
                                error = null
                            },
                            label = { Text("Contrasena") },
                            singleLine = true,
                            visualTransformation =
                                PasswordVisualTransformation(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = telefono,
                            onValueChange = {
                                telefono = it.filter { c ->
                                    c in '0'..'9'
                                }.take(8)
                                error = null
                            },
                            label = { Text("Telefono") },
                            prefix = { Text("+569 ") },
                            placeholder = { Text("12345678") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone
                            ),
                            supportingText = {
                                Text("Ingresa los 8 digitos restantes")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = correo,
                            onValueChange = {
                                correo = it
                                error = null
                            },
                            label = { Text("Correo corporativo") },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        error?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            enabled = !enviando,
                            onClick = {
                                when {
                                    !rutValido ->
                                        error = "Ingresa un RUT valido"

                                    telefono.length != 8 ->
                                        error = "Completa el telefono"

                                    !android.util.Patterns.EMAIL_ADDRESS
                                        .matcher(correo.trim()).matches() ->
                                        error = "Ingresa un correo valido"

                                    else -> {
                                        enviando = true

                                        val resultado = cuentas.registrar(
                                            usuario,
                                            clave,
                                            nombre,
                                            rut,
                                            "+569$telefono",
                                            correo.trim(),
                                            onResultado = { respuesta ->
                                                enviando = false

                                                if (respuesta == null) {
                                                    enviado = true
                                                    clave = ""
                                                } else {
                                                    error = respuesta
                                                }
                                            }
                                        )

                                        if (resultado != null) {
                                            enviando = false
                                            error = resultado
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AzulLogin
                            ),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(
                                if (enviando) "Enviando..."
                                else "Enviar solicitud",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = onVolver,
                            enabled = !enviando
                        ) {
                            Text(
                                "Volver al inicio de sesion",
                                color = AzulLogin
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampoRegistro(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
