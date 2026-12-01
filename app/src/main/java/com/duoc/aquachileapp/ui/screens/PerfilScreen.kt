package com.duoc.aquachileapp.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquachileapp.R
import com.duoc.aquachileapp.model.Usuario
import com.duoc.aquachileapp.viewmodel.CuentasViewModel
import com.duoc.aquachileapp.viewmodel.PerfilViewModel
import com.duoc.aquachileapp.data.Remote.PerfilEdicionDto
import com.duoc.aquachileapp.ui.components.recordarSinInternet
import com.duoc.aquachileapp.ui.components.PastillaTab
import com.duoc.aquachileapp.ui.theme.Morado
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PerfilScreen(
    usuario: Usuario?,
    cuentas: CuentasViewModel? = null,
    onActualizarPerfil: ((Usuario) -> Unit)? = null,
    vm: PerfilViewModel = viewModel()
) {
    if (usuario == null) {
        Text("No hay una sesion activa")
        return
    }

    val offline = recordarSinInternet()

    var editando by remember(usuario.id) {
        mutableStateOf(false)
    }

    var tab by remember { mutableIntStateOf(0) }

    var nombre by remember(usuario) {
        mutableStateOf(usuario.nombre)
    }
    var correo by remember(usuario) {
        mutableStateOf(usuario.correo)
    }
    var telefono by remember(usuario) {
        mutableStateOf(usuario.telefono)
    }
    var edad by remember(usuario) {
        mutableStateOf(usuario.edad.toString())
    }
    var peso by remember(usuario) {
        mutableStateOf(usuario.pesoKg.toString())
    }
    var altura by remember(usuario) {
        mutableStateOf(usuario.alturaCm.toString())
    }
    var examen by remember(usuario) {
        mutableStateOf(usuario.examenPreocupacionalVigente)
    }
    var esfuerzo by remember(usuario) {
        mutableStateOf(usuario.testEsfuerzoVigente)
    }
    var puntaje by remember(usuario) {
        mutableStateOf(usuario.puntajeEscuelaCalbuco.toString())
    }

    var errorLocal by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(usuario.id, offline) {
        if (!offline) {
            vm.cargar {
                onActualizarPerfil?.invoke(it)
            }
        }
    }

    val disponibilidad = vm.disponibilidad
        ?.takeIf { it.id == usuario.id && !offline }

    val estado = when (disponibilidad?.disponibilidad) {
        "DISPONIBLE" -> "ACTIVO"
        "EN_DESCANSO" -> "EN DESCANSO"
        else -> "SIN VERIFICAR"
    }

    val colorEstado = when (estado) {
        "ACTIVO" -> Color(0xFF047857)
        "EN DESCANSO" -> Color(0xFFD97706)
        else -> Color(0xFF64748B)
    }

    val colorBoton = if (offline) {
        Color(0xFF64748B)
    } else Morado

    val habilitado = editando && !vm.cargando && !offline

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Image(
                painter = painterResource(
                    if (usuario.esSupervisor)
                        R.drawable.supervisor_demo
                    else R.drawable.buzo_demo
                ),
                contentDescription = "Foto de perfil",
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    usuario.nombre,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    usuario.rol,
                    color = Color(0xFF64748B)
                )
            }
        }

        if (!usuario.esSupervisor) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(3.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Disponibilidad de buceo",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        estado,
                        color = colorEstado,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Ultima inmersion: " +
                            fechaPerfil(disponibilidad?.ultimaInmersion)
                    )

                    Text(
                        "Proxima disponibilidad: " +
                            fechaPerfil(disponibilidad?.proximaDisponibilidad)
                    )

                    Text(
                        when (estado) {
                            "ACTIVO" ->
                                "Descanso de 24 horas cumplido."
                            "EN DESCANSO" ->
                                "Debe completar las 24 horas de descanso."
                            else ->
                                "No Historial Verificable o Conexion"
                        },
                        color = colorEstado
                    )

                    Text(
                        "No constituye una autorizacion de inmersion.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedButton(
                        enabled = !offline && !vm.cargando && !editando,
                        onClick = {
                            vm.cargar {
                                onActualizarPerfil?.invoke(it)
                            }
                        }
                    ) {
                        Text("Actualizar disponibilidad")
                    }
                }
            }
        }

        if (offline) {
            Text(
                "Modo offline: perfil de solo lectura.",
                color = Color(0xFF64748B)
            )
        }

        if (vm.cargando) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(
                10.dp, Alignment.CenterHorizontally
            )
        ) {
            PastillaTab(
                texto = "Informacion personal",
                seleccionada = tab == 0,
                onClick = { tab = 0 }
            )
            PastillaTab(
                texto = "Biometricos y buceo",
                seleccionada = tab == 1,
                onClick = { tab = 1 }
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tab == 0) {
                    CampoPerfil("Nombre", nombre, habilitado) {
                        nombre = it
                    }
                    CampoPerfil("Correo", correo, habilitado) {
                        correo = it
                    }
                    CampoPerfil("Telefono", telefono, habilitado) {
                        telefono = it
                    }
                    CampoPerfil("RUT", usuario.rut, false) {}
                    CampoPerfil("Rol", usuario.rol, false) {}
                } else {
                    Text(
                        "Datos y acreditaciones simuladas",
                        fontWeight = FontWeight.Bold
                    )

                                        val imc = if (usuario.alturaCm > 0 && usuario.pesoKg > 0) {
                        usuario.pesoKg / Math.pow(usuario.alturaCm / 100.0, 2.0)
                    } else null

                    val evaluacion = if (
                        usuario.edad > 0 &&
                        usuario.pesoKg > 0 &&
                        usuario.alturaCm > 0
                    ) {
                        com.duoc.aquachileapp.domain.Reglas.evaluarValidacion(
                            edad = usuario.edad,
                            pesoKg = usuario.pesoKg,
                            alturaCm = usuario.alturaCm,
                            examenPreocupacionalVigente = usuario.examenPreocupacionalVigente,
                            testEsfuerzoVigente = usuario.testEsfuerzoVigente,
                            puntajeEscuelaCalbuco = usuario.puntajeEscuelaCalbuco,
                            sistolica = 120,
                            diastolica = 80,
                            saturacion = 98,
                            alertasSalud = emptyList(),
                            itemsChecklist = emptyList()
                        )
                    } else null

                    HorizontalDivider()

                    Text(
                        "Resumen biometrico",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "IMC: " + (imc?.let {
                            String.format(java.util.Locale.US, "%.1f", it)
                        } ?: "Sin datos")
                    )

                    if (!usuario.examenPreocupacionalVigente ||
                        !usuario.testEsfuerzoVigente ||
                        usuario.puntajeEscuelaCalbuco < 70 ||
                        evaluacion == null
                    ) {
                        Text(
                            "Acreditaciones pendientes de revision",
                            color = Color(0xFFD97706),
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            "Acreditaciones simuladas registradas",
                            color = Color(0xFF047857),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        "Evaluacion referencial. No acredita aptitud medica ni autoriza una inmersion.",
                        style = MaterialTheme.typography.bodySmall
                    )

                    CampoPerfil("Edad", edad, habilitado) {
                        edad = it
                    }
                    CampoPerfil("Peso (kg)", peso, habilitado) {
                        peso = it
                    }
                    CampoPerfil("Altura (cm)", altura, habilitado) {
                        altura = it
                    }
                    CampoPerfil(
                        "Puntaje Escuela Calbuco (0-100)",
                        puntaje,
                        habilitado
                    ) {
                        puntaje = it
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Examen preocupacional vigente",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = examen,
                            enabled = habilitado,
                                                        colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF16A34A),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFCBD5E1),
                                disabledCheckedThumbColor = Color.White,
                                disabledCheckedTrackColor = Color(0xFF16A34A),
                                disabledUncheckedThumbColor = Color.White,
                                disabledUncheckedTrackColor = Color(0xFFCBD5E1),
                                disabledCheckedBorderColor = Color.Transparent
                            ),
                            onCheckedChange = { examen = it }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Test de esfuerzo vigente",
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = esfuerzo,
                            enabled = habilitado,
                                                        colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFF16A34A),
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = Color(0xFFCBD5E1),
                                disabledCheckedThumbColor = Color.White,
                                disabledCheckedTrackColor = Color(0xFF16A34A),
                                disabledUncheckedThumbColor = Color.White,
                                disabledUncheckedTrackColor = Color(0xFFCBD5E1),
                                disabledCheckedBorderColor = Color.Transparent
                            ),
                            onCheckedChange = { esfuerzo = it }
                        )
                    }
                }
            }
        }

        if (!editando) {
            Button(
                enabled = !offline && !vm.cargando,
                onClick = {
                    nombre = usuario.nombre
                    correo = usuario.correo
                    telefono = usuario.telefono
                    edad = usuario.edad.toString()
                    peso = usuario.pesoKg.toString()
                    altura = usuario.alturaCm.toString()
                    examen = usuario.examenPreocupacionalVigente
                    esfuerzo = usuario.testEsfuerzoVigente
                    puntaje = usuario.puntajeEscuelaCalbuco.toString()
                    errorLocal = null
                    editando = true
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorBoton
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Editar perfil")
            }
        }

        if (editando) {
            Button(
                enabled = habilitado,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorBoton
                ),
                onClick = {
                    val e = edad.toIntOrNull()
                    val p = peso.replace(",", ".").toDoubleOrNull()
                    val a = altura.replace(",", ".").toDoubleOrNull()
                    val pt = puntaje.toIntOrNull()

                    if (
                        nombre.isBlank() ||
                        correo.isBlank() ||
                        telefono.isBlank() ||
                        e == null || e !in 18..100 ||
                        p == null || p !in 30.0..300.0 ||
                        a == null || a !in 100.0..250.0 ||
                        pt == null || pt !in 0..100
                    ) {
                        errorLocal = "Revisa los datos ingresados."
                    } else {
                        errorLocal = null

                        vm.guardar(
                            PerfilEdicionDto(
                                nombre = nombre.trim(),
                                correo = correo.trim(),
                                telefono = telefono.trim(),
                                edad = e,
                                pesoKg = p,
                                alturaCm = a,
                                examenPreocupacionalVigente = examen,
                                testEsfuerzoVigente = esfuerzo,
                                puntajeEscuelaCalbuco = pt
                            )
                        ) {
                            onActualizarPerfil?.invoke(it)
                            editando = false
                        }
                    }
                }
            ) {
                Text("Guardar cambios")
            }

            OutlinedButton(
                enabled = !vm.cargando,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    nombre = usuario.nombre
                    correo = usuario.correo
                    telefono = usuario.telefono
                    edad = usuario.edad.toString()
                    peso = usuario.pesoKg.toString()
                    altura = usuario.alturaCm.toString()
                    examen = usuario.examenPreocupacionalVigente
                    esfuerzo = usuario.testEsfuerzoVigente
                    puntaje = usuario.puntajeEscuelaCalbuco.toString()
                    errorLocal = null
                    editando = false
                }
            ) {
                Text("Cancelar")
            }
        }

        (errorLocal ?: vm.error)?.let {
            Text(it, color = Color(0xFFDC2626))
        }

        if (!editando) {
            vm.mensaje?.let {
                Text(
                    it,
                    color = Color(0xFF047857),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CampoPerfil(
    etiqueta: String,
    valor: String,
    editable: Boolean,
    cambiar: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = cambiar,
        label = { Text(etiqueta) },
        readOnly = !editable,
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun fechaPerfil(valor: String?): String {
    if (valor.isNullOrBlank()) return "Sin registro"

    return runCatching {
        Instant.parse(valor)
            .atZone(ZoneId.of("America/Santiago"))
            .format(
                DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
            )
    }.getOrDefault(valor)
}