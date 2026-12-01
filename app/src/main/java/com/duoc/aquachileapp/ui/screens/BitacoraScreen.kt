package com.duoc.aquachileapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.duoc.aquachileapp.data.Remote.SesionSegura
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.duoc.aquachileapp.ui.components.Campo
import com.duoc.aquachileapp.ui.components.CampoDesplegableCentro
import com.duoc.aquachileapp.ui.components.FondoBarra
import com.duoc.aquachileapp.ui.theme.Morado
import com.duoc.aquachileapp.viewmodel.BitacoraViewModel

@Composable
fun BitacoraScreen(
    vm: BitacoraViewModel = viewModel(),
    nombreBuzo: String? = null,
    nombreSupervisor: String? = null
) {
    val esSupervisor = SesionSegura.usuario?.rol
        ?.equals("Supervisor", ignoreCase = true) == true

    LaunchedEffect(Unit) {
        vm.cargarCatalogoBuzos()
    }

    var selectorAbierto by remember {
        mutableStateOf(false)
    }

    var busquedaBitacora by remember { mutableStateOf("") }
    var filtroBitacora by remember { mutableStateOf("Últimos") }
    var menuFiltroAbierto by remember { mutableStateOf(false) }

    val opcionesFiltro = listOf(
        "Últimos", "Antiguos", "Revisados", "Alerta", "Pendientes"
    )

    val registrosFiltrados = vm.registrosBitacora
        .filter { bit ->
            bit.buzo.contains(busquedaBitacora.trim(), ignoreCase = true)
        }
        .filter { bit ->
            when (filtroBitacora) {
                "Revisados" -> bit.estadoRevision == "REVISADA"
                "Alerta" -> bit.tieneAlerta
                "Pendientes" -> bit.estadoRevision != "REVISADA"
                else -> true
            }
        }
        .sortedWith(
            compareBy<com.duoc.aquachileapp.model.BitacoraPostInmersion> {
                runCatching {
                    java.time.LocalDateTime.parse(
                        it.fechaHora,
                        java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
                    )
                }.getOrDefault(java.time.LocalDateTime.MIN)
            }.thenBy { it.id }
        )
        .let {
            if (filtroBitacora == "Antiguos") it
            else it.reversed()
        }

    val scrollBitacora = rememberScrollState()
    val scopeBitacora = rememberCoroutineScope()

    val vDescNum = vm.velDescensoStr.toDoubleOrNull() ?: 0.0
    val vAscNum = vm.velAscensoStr.toDoubleOrNull() ?: 0.0

    val excesoDesc = vDescNum > 24.0
    val excesoAsc = vAscNum > 9.0
    val hayAlertaEnVivo = excesoDesc || excesoAsc

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoBarra)
            .verticalScroll(scrollBitacora)
    ) {

        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Bitácora Post-Inmersión",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Registro de telemetría: tiempo de fondo, profundidad y velocidades de inmersión",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Contenedor Blanco
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 600.dp)
                .background(
                    Color.White,
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Text(
                text = if (vm.idEnEdicion != null)
                    "Editar Telemetria Post-Inmersion"
                else
                    "Registrar Nueva Telemetria Post-Inmersion",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2937)
            )

            CampoDesplegableCentro(
                valor = vm.centro,
                alSeleccionar = { vm.centro = it }
            )

            Text(
                "Buzo a cargo",
                fontWeight = FontWeight.Bold
            )

            Box {
                OutlinedButton(
                    onClick = { selectorAbierto = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        vm.buzo.ifBlank {
                            "Seleccionar buzo"
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    Text("▼")
                }

                DropdownMenu(
                    expanded = selectorAbierto,
                    onDismissRequest = {
                        selectorAbierto = false
                    }
                ) {
                    vm.catalogoBuzos.forEach { buzo ->
                        DropdownMenuItem(
                            text = { Text(buzo.nombre) },
                            onClick = {
                                vm.seleccionarBuzo(buzo)
                                selectorAbierto = false
                            }
                        )
                    }
                }
            }

            vm.errorCatalogo?.let {
                Text(it, color = Color(0xFFD97706))

                OutlinedButton(
                    onClick = { vm.cargarCatalogoBuzos() }
                ) {
                    Text("Reintentar")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val fecha = vm.fechaFinInmersion
                    .substringBefore(" ")

                val hora = vm.fechaFinInmersion
                    .substringAfter(" ", "")

                OutlinedTextField(
                    value = fecha.filter { it.isDigit() },
                    onValueChange = { entrada ->
                        val digitos = entrada.filter { it.isDigit() }.take(8)
                        val formateada = buildString {
                            digitos.forEachIndexed { i, c ->
                                if (i == 2 || i == 4) append("-")
                                append(c)
                            }
                        }
                        vm.fechaFinInmersion = "$formateada $hora"
                    },
                    label = { Text("Fecha") },
                    placeholder = { Text("dd-MM-yyyy") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    visualTransformation = FormatoBitacora(listOf(2, 4), '-'),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )

                OutlinedTextField(
                    value = hora.filter { it.isDigit() },
                    onValueChange = { entrada ->
                        val digitos = entrada.filter { it.isDigit() }.take(4)
                        val formateada = if (digitos.length > 2) {
                            digitos.take(2) + ":" + digitos.drop(2)
                        } else digitos

                        vm.fechaFinInmersion = "$fecha $formateada"
                    },
                    label = { Text("Hora") },
                    placeholder = { Text("HH:mm") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    visualTransformation = FormatoBitacora(listOf(2), ':'),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }

            Text(
                "Desde esta fecha se calculan las 24 horas de descanso.",
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(
                    valor = vm.tiempoFondoStr,
                    alCambiar = { vm.tiempoFondoStr = it },
                    etiqueta = "Tiempo Fondo (min)",
                    modifier = Modifier.weight(1f),
                    numero = true
                )
                Campo(
                    valor = vm.profundidadStr,
                    alCambiar = { vm.profundidadStr = it },
                    etiqueta = "Profundidad Máx (m)",
                    modifier = Modifier.weight(1f),
                    numero = true
                )
            }

            // Velocidades de Descenso y Ascenso
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(
                    valor = vm.velDescensoStr,
                    alCambiar = { vm.velDescensoStr = it },
                    etiqueta = "Descenso (m/min - máx 24)",
                    modifier = Modifier.weight(1f),
                    numero = true
                )
                Campo(
                    valor = vm.velAscensoStr,
                    alCambiar = { vm.velAscensoStr = it },
                    etiqueta = "Ascenso (m/min - máx 9)",
                    modifier = Modifier.weight(1f),
                    numero = true
                )
            }

            // Panel de Detección de Alerta en Vivo al Jefe de Centro
            if (hayAlertaEnVivo) {
                Surface(
                    color = Color(0xFFFEE2E2),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AddAlert,
                                contentDescription = "Alerta",
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ALERTA AUTOMÁTICA AL JEFE DE CENTRO",
                                color = Color(0xFFDC2626),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        if (excesoDesc) {
                            Text(
                                text = "• Exceso Velocidad de Descenso: $vDescNum m/min (Límite máximo permitido: 24.0 m/min)",
                                color = Color(0xFF991B1B),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (excesoAsc) {
                            Text(
                                text = "• ALERTA CRÍTICA: Exceso Velocidad de Ascenso: $vAscNum m/min (Límite máximo seguro: 9.0 m/min - Riesgo Descompresivo)",
                                color = Color(0xFF991B1B),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Campo(
                valor = vm.observaciones,
                alCambiar = { vm.observaciones = it },
                etiqueta = "Observaciones de la Inmersión"
            )

            vm.error?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            vm.errorServidor?.let { err ->

                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    vm.registrar(nombreBuzo = nombreBuzo)
                },

                enabled = !vm.guardadoOcupado,

                colors = ButtonDefaults.buttonColors(

                    containerColor =
                        if (hayAlertaEnVivo)
                            Color(0xFFDC2626)
                        else
                            Morado,

                    contentColor = Color.White,

                    disabledContainerColor =
                        if (vm.mensajeGuardado != null)
                            Color(0xFF16A34A)
                        else
                            Color(0xFF94A3B8),

                    disabledContentColor = Color.White
                ),

                shape = RoundedCornerShape(24.dp),

                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)

            ) {

                Icon(
                    imageVector = when {
                        vm.mensajeGuardado != null ->
                            Icons.Default.CheckCircle

                        hayAlertaEnVivo ->
                            Icons.Default.Warning

                        else ->
                            Icons.Default.Save
                    },

                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = when {

                        vm.mensajeGuardado != null ->
                            vm.mensajeGuardado.orEmpty()

                        vm.guardandoBitacora ->
                            "Guardando..."

                        vm.idEnEdicion != null ->
                            "Guardar cambios"

                        hayAlertaEnVivo ->
                            "Guardar y Notificar Alerta a Jefe de Centro"

                        else ->
                            "Guardar Registros de Inmersion"
                    },

                    fontWeight = FontWeight.Bold
                )
            }

                        Text(
                text = "Historial de Bitácoras de Inmersión",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2937)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = busquedaBitacora,
                    onValueChange = { busquedaBitacora = it },
                    label = { Text("Buscar buzo") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f)
                )

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { menuFiltroAbierto = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = filtroBitacora + " ▼",
                            fontSize = 12.sp
                        )
                    }

                    DropdownMenu(
                        expanded = menuFiltroAbierto,
                        onDismissRequest = {
                            menuFiltroAbierto = false
                        }
                    ) {
                        opcionesFiltro.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion) },
                                onClick = {
                                    filtroBitacora = opcion
                                    menuFiltroAbierto = false
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Mostrando ${registrosFiltrados.size} de ${vm.registrosBitacora.size} registros",
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )

            if (registrosFiltrados.isEmpty()) {
                Text(
                    text = "No se encontraron bitácoras",
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(12.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                registrosFiltrados.forEach { bit ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (bit.tieneAlerta) Color(0xFFFEF2F2) else Color(0xFFF9FAFB)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // ESTADO ARRIBA para no alterar los mensajes de alerta o parametros normales
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {

                                Surface(
                                    color =
                                        if (bit.tieneAlerta) {
                                            Color(0xFFFEE2E2)
                                        } else {
                                            Color(0xFFD1FAE5)
                                        },

                                    shape = RoundedCornerShape(12.dp)
                                ) {

                                    Text(
                                        text =
                                            if (bit.tieneAlerta) {
                                                "Alerta Jefe Centro 🚨"
                                            } else {
                                                "Parámetros Normales ✓"
                                            },

                                        color =
                                            if (bit.tieneAlerta) {
                                                Color(0xFFDC2626)
                                            } else {
                                                Color(0xFF047857)
                                            },

                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,

                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 5.dp
                                        )
                                    )
                                }
                            }


                            // NOMBRE ABAJO
                            Text(
                                text = "${bit.centro} · ${bit.buzo}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Fecha/Hora: ${bit.fechaHora} | Fondo: ${bit.tiempoFondoMin} min | Prof: ${bit.profundidadMaxM} m",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF4B5563)
                            )

                            //MOSTRAR ESTADO DE REVISION
                            Surface(
                                color =
                                    if (bit.estadoRevision == "REVISADA") {
                                        Color(0xFFD1FAE5)
                                    } else {
                                        Color(0xFFFEF3C7)
                                    },
                                shape = RoundedCornerShape(10.dp)
                            ) {

                                Text(
                                    text =
                                        if (bit.estadoRevision == "REVISADA") {

                                            "✓ Revisada"

                                        } else {

                                            "Pendiente de revisión"
                                        },
                                    color =
                                        if (bit.estadoRevision == "REVISADA") {
                                            Color(0xFF047857)
                                        } else {
                                            Color(0xFFB45309)
                                        },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 5.dp
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = if (bit.excesoDescenso) Color(0xFFFEE2E2) else Color(0xFFEFF6FF),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("Descenso", fontSize = 10.sp, color = Color(0xFF6B7280))
                                        Text(
                                            "${bit.velocidadDescensoMMin} m/min",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (bit.excesoDescenso) Color(0xFFDC2626) else Morado
                                        )
                                        if (bit.excesoDescenso) Text(">24 m/min (Exceso)", fontSize = 9.sp, color = Color(0xFFDC2626))
                                    }
                                }

                                Surface(
                                    color = if (bit.excesoAscenso) Color(0xFFFEE2E2) else Color(0xFFEFF6FF),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text("Ascenso", fontSize = 10.sp, color = Color(0xFF6B7280))
                                        Text(
                                            "${bit.velocidadAscensoMMin} m/min",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (bit.excesoAscenso) Color(0xFFDC2626) else Morado
                                        )
                                        if (bit.excesoAscenso) Text(">9 m/min (Exceso Crítico)", fontSize = 9.sp, color = Color(0xFFDC2626))
                                    }
                                }
                            }

                            if (bit.alertasJefeCentro.isNotEmpty()) {
                                Surface(
                                    color = Color(0xFFFEE2E2),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        bit.alertasJefeCentro.forEach { al ->
                                            Text(al, fontSize = 11.sp, color = Color(0xFF991B1B), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (bit.observaciones.isNotEmpty()) {
                                Text("Observaciones: ${bit.observaciones}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151)
                                )
                            }


                            // ACCIONES DE LA BITÁCORA


                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                // EDITAR
                                Button(
                                    onClick = {
                                        if (!vm.guardadoOcupado) vm.cargarParaEditar(bit)

                                        scopeBitacora.launch {
                                            scrollBitacora.animateScrollTo(0)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Editar",
                                        fontSize = 12.sp
                                    )
                                }


                                // ELIMINAR
                                if (esSupervisor) {
OutlinedButton(
                                    onClick = {
                                        vm.eliminar(bit)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Eliminar",
                                        color = Color.Red,
                                        fontSize = 12.sp
                                    )
                                }
}
                            }



                            // REVISIÓN DEL SUPERVISOR


                            if (esSupervisor && bit.estadoRevision != "REVISADA") {

                                Button(
                                    onClick = {

                                        vm.revisar(
                                            bitacora = bit,
                                            responsable =
                                                nombreSupervisor
                                                    ?: "Supervisor"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {

                                    Text(
                                        "Marcar como revisada"
                                    )
                                }

                            } else if (bit.estadoRevision == "REVISADA") {

                                Surface(
                                    color = Color(0xFFD1FAE5),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {

                                    Column(
                                        modifier = Modifier.padding(10.dp)
                                    ) {

                                        Text(
                                            text = "✓ Bitácora revisada",
                                            color = Color(0xFF047857),
                                            fontWeight = FontWeight.Bold
                                        )

                                        bit.responsableRevision?.let {

                                            Text(
                                                text = "Responsable: $it",
                                                fontSize = 11.sp
                                            )
                                        }

                                        bit.fechaRevision?.let {

                                            Text(
                                                text = "Fecha revisión: $it",
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


private class FormatoBitacora(
    private val posiciones: List<Int>,
    private val separador: Char
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text

        val resultado = buildString {
            original.forEachIndexed { i, c ->
                if (i in posiciones) append(separador)
                append(c)
            }
        }

        val limites = (0..original.length).map { offset ->
            offset + posiciones.count {
                it <= offset && it < original.length
            }
        }

        val mapa = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return limites[offset.coerceIn(0, original.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return limites.indexOfLast {
                    it <= offset
                }.coerceAtLeast(0)
            }
        }

        return TransformedText(
            AnnotatedString(resultado),
            mapa
        )
    }
}