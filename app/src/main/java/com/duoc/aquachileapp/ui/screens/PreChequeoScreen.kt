package com.duoc.aquachileapp.ui.screens

import android.content.Context
import com.duoc.aquachileapp.domain.EstadoPuerto
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import com.duoc.aquachileapp.ui.components.recordarSinInternet
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import com.duoc.aquachileapp.data.Remote.BuzoResumenDto
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.duoc.aquachileapp.data.local.PreferenciasCentro
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.duoc.aquachileapp.model.Estado
import com.duoc.aquachileapp.model.PREGUNTAS_SALUD
import com.duoc.aquachileapp.model.PreChequeo
import com.duoc.aquachileapp.model.Usuario
import com.duoc.aquachileapp.ui.components.Campo
import com.duoc.aquachileapp.ui.components.CampoDesplegableCentro
import com.duoc.aquachileapp.ui.components.EtiquetaSalud
import com.duoc.aquachileapp.ui.components.FilaChecklist
import com.duoc.aquachileapp.ui.components.FondoBarra
import com.duoc.aquachileapp.ui.components.Fotos
import com.duoc.aquachileapp.ui.components.TarjetaEvidenciaEquipo
import com.duoc.aquachileapp.ui.theme.Morado
import com.duoc.aquachileapp.viewmodel.NuevoViewModel
import java.io.File

private fun crearUriFoto(context: Context): Uri {
    val carpeta = File(context.filesDir, "fotos").apply { mkdirs() }
    val archivo = File.createTempFile("pre_", ".jpg", carpeta)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}

fun esImagen(context: Context, uriString: String): Boolean {
    val mimeType = runCatching { context.contentResolver.getType(Uri.parse(uriString)) }.getOrNull()
    if (mimeType != null) return mimeType.startsWith("image/")
    return uriString.substringAfterLast('.', "").lowercase() in listOf("jpg", "jpeg", "png", "webp", "gif", "bmp") || uriString.contains("fotos")
}

fun nombreArchivo(context: Context, uriString: String): String {
    val uri = Uri.parse(uriString)
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && i >= 0) c.getString(i) else null
        } ?: uri.lastPathSegment ?: "Archivo adjunto"
    } catch (e: SecurityException) {
        "Archivo sin permiso de acceso"
    } catch (e: Exception) {
        "Archivo no disponible"
    }
}

@Composable
fun PreChequeoScreen(
    vm: NuevoViewModel,
    usuario: Usuario?,
    onGuardar: (PreChequeo) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sinInternet = recordarSinInternet()
    val evaluados = vm.items.count { it.estado != Estado.PENDIENTE }
    val totalItems = vm.items.size
    var uriFotoTomada by rememberSaveable { mutableStateOf<Uri?>(null) }
    var itemParaFotoIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var equipoTargetId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(usuario?.id, sinInternet) {
        vm.cargarBuzos(context)
    }

    LaunchedEffect(Unit) {
        // Solo cargar datos del usuario
        // cuando estamos creando uno nuevo.
        if (vm.idEnEdicion == null) {

            vm.prepararDatos(usuario)
            val centroGuardado = PreferenciasCentro.leer(context)
            if (vm.idEnEdicion == null && vm.centro == "Centro Puerto Montt" && centroGuardado != null) {
                vm.centro = centroGuardado
            }
        }
    }

    val camaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        if (exito) {
            uriFotoTomada?.let { uri ->
                val str = uri.toString()
                if (equipoTargetId != null) {
                    vm.adjuntarFotoEquipo(equipoTargetId!!, str)
                } else if (itemParaFotoIndex != null) {
                    vm.agregarFotoItem(itemParaFotoIndex!!, str)
                } else {
                    if (str !in vm.fotos) vm.fotos.add(str)
                }
            }
        }
    }

    val selectorFotos = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            val str = copiarAdjuntoLocal(context, uri) ?: return@forEach
            if (equipoTargetId != null) {
                vm.adjuntarFotoEquipo(equipoTargetId!!, str)
            } else if (itemParaFotoIndex != null) {
                vm.agregarFotoItem(itemParaFotoIndex!!, str)
            } else {
                if (str !in vm.fotos) vm.fotos.add(str)
            }
        }
    }

    val selectorArchivos = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { uri ->
            val str = copiarAdjuntoLocal(context, uri) ?: return@forEach
            if (str !in vm.fotos) {
                vm.fotos.add(str)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (totalItems > 0) {
            Column(
                modifier = Modifier.fillMaxWidth().background(Color.White)
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("$evaluados de $totalItems ítems evaluados", fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF334155), fontSize = 12.sp)
                LinearProgressIndicator(
                    progress = { evaluados.toFloat() / totalItems.toFloat() },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF64748B), trackColor = Color(0xFFE5E7EB)
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxSize()
                .background(if (sinInternet) Brush.verticalGradient(listOf(Color(0xFF64748B), Color.White)) else FondoBarra)
                .verticalScroll(rememberScrollState())
        ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nuevo pre-chequeo",
                color = Color.White,
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Datos de la faena",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.titleMedium
            )

            CampoDesplegableCentro(
                valor = vm.centro,
                alSeleccionar = { centro ->
                    vm.centro = centro
                    scope.launch { PreferenciasCentro.guardar(context, centro) }
                },
                sobreMorado = true
            )
            OutlinedTextField(
                value = vm.buzo.ifBlank { "Sin seleccionar" },
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text("Buzo") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                    focusedLabelColor = Color.White,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.8f)
                )
            )
            Campo(vm.supervisor, { vm.supervisor = it }, "Supervisor", sobreMorado = true)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 600.dp)
                .background(
                    Color.White,
                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // ---- Acreditaciones de Perfil del Buzo ----

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF9FAFB)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Requisitos de faena EFT",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Datos simulados para evaluacion academica",
                        style = MaterialTheme.typography.bodySmall
                    )

                    Campo(
                        vm.profundidadMetros,
                        { vm.profundidadMetros = it },
                        "Profundidad (1 a 40 metros)",
                        numero = true
                    )

                    Text(
                        "Rango: ${vm.evaluacionEft.rangoProfundidad ?: "Sin definir"}"
                    )

                    if (usuario?.esSupervisor == true) {
                        SelectorBuzoEft(
                            etiqueta = "Buzo principal",
                            seleccionado = vm.buzoPrincipalId,
                            opciones = vm.buzosRegistrados,
                            alSeleccionar = vm::seleccionarPrincipal
                        )
                    }

                }
            }

            TarjetaRequisitoEft("Buzo de emergencia") {

                SelectorBuzoEft(
                    etiqueta = "Seleccionar buzo",
                    seleccionado = vm.buzoEmergenciaId,
                    opciones = vm.buzosRegistrados.filter {
                        it.id.toString() != vm.buzoPrincipalId
                    },
                    alSeleccionar = vm::seleccionarEmergencia
                )

                val emergencia = vm.buzosRegistrados.firstOrNull {
                    it.id.toString() == vm.buzoEmergenciaId
                }

                val estadoEmergencia = when {
                    vm.buzoEmergenciaId.isBlank() ->
                        "Selecciona un buzo de emergencia"

                    sinInternet ->
                        "Buzo no disponible: Sin conexion"

                    !vm.catalogoVerificado ->
                        "Buzo no disponible: Sin verificar"

                    emergencia == null ->
                        "Buzo no disponible: Sin registro"

                    !emergencia.habilitado ->
                        "Buzo no disponible: Cuenta no habilitada"

                    emergencia.disponibilidad == "EN_DESCANSO" ->
                        "Buzo no disponible: En descanso"

                    vm.emergenciaDisponible ->
                        "Buzo disponible"

                    else ->
                        "Buzo no disponible: Historial sin verificar"
                }

                Text(
                    estadoEmergencia,
                    color = if (
                        !sinInternet &&
                        vm.catalogoVerificado &&
                        vm.emergenciaDisponible
                    ) Color(0xFF047857)
                    else Color(0xFFB45309),
                    fontWeight = FontWeight.SemiBold
                )

                if (vm.cargandoBuzos) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                vm.errorBuzos?.let {
                    Text(
                        it,
                        color = Color(0xFFB45309),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            TarjetaRequisitoEft("Estado simulado del puerto") {

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EstadoPuerto.entries.forEach { estado ->

                        val seleccionado = vm.estadoPuerto == estado

                        val color = when (estado) {
                            EstadoPuerto.ABIERTO -> Color(0xFF047857)
                            EstadoPuerto.CERRADO -> Color(0xFFDC2626)
                            else -> Color(0xFF64748B)
                        }

                        OutlinedButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                vm.estadoPuerto = estado
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (seleccionado)
                                    color.copy(alpha = 0.12f)
                                else Color.Transparent,
                                contentColor = if (seleccionado)
                                    color
                                else Color(0xFF475569)
                            )
                        ) {
                            Text(
                                when (estado) {
                                    EstadoPuerto.ABIERTO -> "Abierto"
                                    EstadoPuerto.CERRADO -> "Cerrado"
                                    else -> "Sin verificar"
                                },
                                fontWeight = if (seleccionado)
                                    FontWeight.Bold
                                else FontWeight.Normal
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = vm.astVigente,
                        onCheckedChange = {
                            vm.astVigente = it
                        }
                    )

                    Text("Documento AST vigente")
                }
            }

            TarjetaRequisitoEft("Descanso obligatorio de 24 horas") {

                val principal = vm.buzosRegistrados.firstOrNull {
                    it.id.toString() == vm.buzoPrincipalId
                }

                val disponible = !sinInternet &&
                    vm.catalogoVerificado &&
                    principal?.historialVerificado == true &&
                    principal.disponibilidad == "DISPONIBLE"

                val descanso = when {
                    sinInternet || !vm.catalogoVerificado ->
                        "Sin verificar"

                    principal?.disponibilidad == "EN_DESCANSO" ->
                        "Actualmente en reposo"

                    disponible ->
                        "Disponible"

                    else ->
                        "Sin verificar"
                }

                Text(
                    descanso,
                    fontWeight = FontWeight.Bold,
                    color = if (disponible)
                        Color(0xFF047857)
                    else Color(0xFFB45309)
                )

                Text(
                    "Ultima inmersion: " +
                        vm.ultimaInmersion.ifBlank {
                            "Sin registro"
                        }
                )

                Text(
                    "Proxima disponibilidad: " +
                        (vm.evaluacionEft.proximaDisponibilidad?.format(
                            java.time.format.DateTimeFormatter
                                .ofPattern("dd-MM-yyyy HH:mm")
                        ) ?: "Sin verificar")
                )

                if (descanso == "Sin verificar") {
                    Text(
                        "No Historial Verificable o Conexion",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B)
                    )
                }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !sinInternet && !vm.cargandoBuzos,
                    onClick = {
                        scope.launch {
                            vm.cargarBuzos(context)
                        }
                    }
                ) {
                    Text("Actualizar disponibilidad")
                }
            }

            val valRes = vm.validacion
            val evaluacion = vm.evaluacionEft

            val motivos = (
                evaluacion.bloqueos +
                valRes.motivosBloqueo
            ).distinct()

            val advertencias = (
                evaluacion.advertencias +
                valRes.advertencias
            ).distinct()

            val bloqueado = sinInternet || vm.bloqueadoEft

            TarjetaRequisitoEft("Resultado preventivo") {

                val colorResultado = when {
                    bloqueado -> Color(0xFFDC2626)
                    advertencias.isNotEmpty() -> Color(0xFFB45309)
                    else -> Color(0xFF047857)
                }

                Surface(
                    color = colorResultado.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (bloqueado)
                                Icons.Default.Lock
                            else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = colorResultado
                        )

                        Text(
                            when {
                                bloqueado -> "BLOQUEADO"
                                advertencias.isNotEmpty() -> "OBSERVADO"
                                else -> "CORRECTO"
                            },
                            color = colorResultado,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (sinInternet) {
                    Text(
                        "Modo offline: pendiente de verificacion.",
                        color = Color(0xFFB45309)
                    )
                }

                motivos.forEach { motivo ->
                    Text(
                        "- $motivo",
                        color = Color(0xFFB91C1C),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                advertencias.forEach { aviso ->
                    Text(
                        "- $aviso",
                        color = Color(0xFFB45309),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!bloqueado && advertencias.isEmpty()) {
                    Text(
                        "Validaciones preventivas correctas.",
                        color = Color(0xFF047857)
                    )
                }

                Text(
                    "Evaluacion preventiva. No autoriza una inmersion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF64748B)
                )
            }

            // ---- Evidencia Fotográfica Obligatoria y Línea Base (Antes del Zarpe) ----
            Text(
                text = "Evidencia Fotográfica Obligatoria (Antes del Zarpe)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Captura de los 4 equipos de seguridad requeridos con metadatos (ID Faena, Equipo, Fecha/Hora, Responsable) y comparación con Línea Base.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF6B7280)
            )

            vm.evidenciasEquipos.forEach { evidencia ->
                TarjetaEvidenciaEquipo(
                    evidencia = evidencia,
                    onTomarFoto = {
                        equipoTargetId = evidencia.idEquipo
                        itemParaFotoIndex = null
                        val uri = crearUriFoto(context)
                        uriFotoTomada = uri
                        camaraLauncher.launch(uri)
                    },
                    onGaleria = {
                        equipoTargetId = evidencia.idEquipo
                        itemParaFotoIndex = null
                        try {
                            selectorFotos.launch(arrayOf("image/*"))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "No hay selector de archivos disponible", Toast.LENGTH_LONG).show()
                        }
                    },
                    onEliminar = {
                        vm.eliminarFotoEquipo(evidencia.idEquipo)
                    }
                )
            }

            // ---- Checklist ----
            Text(
                text = "Checklist de seguridad",
                style = MaterialTheme.typography.titleMedium
            )

            vm.items.forEachIndexed { indice, item ->
                FilaChecklist(
                    item = item,
                    alElegir = { estado -> vm.cambiarEstado(indice, estado) },
                    alCambiarObservacion = { obs -> vm.cambiarObservacion(indice, obs) },
                    onTomarFoto = {
                        equipoTargetId = null
                        itemParaFotoIndex = indice
                        val uri = crearUriFoto(context)
                        uriFotoTomada = uri
                        camaraLauncher.launch(uri)
                    },
                    onGaleria = {
                        equipoTargetId = null
                        itemParaFotoIndex = indice
                        try {
                            selectorFotos.launch(arrayOf("image/*"))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "No hay selector de archivos disponible", Toast.LENGTH_LONG).show()
                        }
                    },
                    onEliminarFoto = { indiceFoto ->
                        vm.eliminarFotoItem(indice, indiceFoto)
                    }
                )
            }

            Campo(vm.observaciones, { vm.observaciones = it }, "Observaciones generales")

            Text(
                text = "Evidencias generales y Archivos",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        equipoTargetId = null
                        itemParaFotoIndex = null
                        val uri = crearUriFoto(context)
                        uriFotoTomada = uri
                        camaraLauncher.launch(uri)
                    }
                ) {
                    Text("Tomar foto")
                }

                OutlinedButton(
                    onClick = {
                        equipoTargetId = null
                        itemParaFotoIndex = null
                        try {
                            selectorFotos.launch(arrayOf("image/*"))
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "No hay selector de archivos disponible", Toast.LENGTH_LONG).show()
                        }
                    }
                ) {
                    Text("Galería")
                }

                OutlinedButton(
                    onClick = {
                        equipoTargetId = null
                        itemParaFotoIndex = null
                        selectorArchivos.launch("*/*")
                    }
                ) {
                    Text("Adjuntar archivo")
                }
            }

            val (imagenes, archivos) = vm.fotos.partition { esImagen(context, it) }

            if (imagenes.isNotEmpty()) {
                Text(
                    text = "Fotos generales (${imagenes.size})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Fotos(
                    fotos = imagenes,
                    onEliminar = { indice ->
                        val fotoAEliminar = imagenes[indice]
                        vm.fotos.remove(fotoAEliminar)
                    }
                )
            }

            if (archivos.isNotEmpty()) {
                Text(
                    text = "Archivos adjuntos (${archivos.size})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    archivos.forEach { uriString ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                                    contentDescription = "Archivo",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = nombreArchivo(context, uriString),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            IconButton(onClick = { vm.fotos.remove(uriString) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Quitar archivo"
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Salud del buzo (datos ficticios)",
                style = MaterialTheme.typography.titleMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Campo(vm.sistolica, { vm.sistolica = it }, "Sistólica", Modifier.weight(1f), numero = true)
                Campo(vm.diastolica, { vm.diastolica = it }, "Diastólica", Modifier.weight(1f), numero = true)
            }

            Campo(vm.saturacion, { vm.saturacion = it }, "Saturación O₂ (%)", numero = true)

            PREGUNTAS_SALUD.forEach { pregunta ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = pregunta in vm.alertas,
                        onCheckedChange = { vm.marcarAlerta(pregunta) }
                    )
                    Text(pregunta)
                }
            }

            vm.salud?.let { nivel ->
                EtiquetaSalud(nivel)
            }

            vm.error?.let { mensaje ->
                Text(
                    text = mensaje,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val preChequeo = vm.crear(soloLocal = sinInternet && vm.idEnEdicion == null)
                    if (preChequeo != null) {
                        onGuardar(preChequeo)
                    }
                },
                enabled = !vm.bloqueadoEft || (sinInternet && vm.idEnEdicion == null),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (valRes.estaBloqueado) Color(0xFFDC2626) else if (sinInternet) Color(0xFF64748B) else Morado,
                    disabledContainerColor = Color(0xFFFCA5A5),
                    disabledContentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (sinInternet && vm.idEnEdicion == null) {
                        Text(
                            "Guardar registro pendiente",
                            fontWeight = FontWeight.Bold
                        )
                    } else if (vm.bloqueadoEft) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Guardado Bloqueado por Seguridad", fontWeight = FontWeight.Bold)
                    } else {
                        Text(
                            text =
                                if (vm.idEnEdicion != null)
                                    "Guardar cambios"
                                else
                                    "Guardar pre-chequeo",

                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
    }
}


@Composable
private fun SelectorBuzoEft(
    etiqueta: String,
    seleccionado: String,
    opciones: List<BuzoResumenDto>,
    alSeleccionar: (BuzoResumenDto) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }

    val nombre = opciones.firstOrNull {
        it.id.toString() == seleccionado
    }?.nombre

    Column {
        Text(
            etiqueta,
            fontWeight = FontWeight.SemiBold
        )

        Box {
            OutlinedButton(
                onClick = { expandido = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = opciones.isNotEmpty()
            ) {
                Text(
                    nombre ?: "Seleccionar buzo",
                    modifier = Modifier.weight(1f)
                )
                Text("▼")
            }

            DropdownMenu(
                expanded = expandido,
                onDismissRequest = { expandido = false }
            ) {
                opciones.forEach { buzo ->
                    DropdownMenuItem(
                        text = {
                            Text(buzo.nombre)
                        },
                        onClick = {
                            alSeleccionar(buzo)
                            expandido = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaRequisitoEft(
    titulo: String,
    contenido: @Composable () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                titulo,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF1F2937)
            )

            contenido()
        }
    }
}