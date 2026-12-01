package com.duoc.aquachileapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.duoc.aquachileapp.model.Resultado
import com.duoc.aquachileapp.model.textoEft
import com.duoc.aquachileapp.ui.components.TarjetaPreChequeo
import com.duoc.aquachileapp.ui.theme.Morado
import com.duoc.aquachileapp.ui.components.recordarSinInternet
import com.duoc.aquachileapp.ui.theme.TextoSuave
import com.duoc.aquachileapp.viewmodel.CuentasViewModel
import com.duoc.aquachileapp.viewmodel.HistorialViewModel
import com.duoc.aquachileapp.viewmodel.WeatherViewModel

data class InfoClima(
    val ciudad: String,
    val temperatura: String,
    val condicion: String,
    val maxMin: String,
    val codigo: Int?,
    val noche: Boolean,
    val offline: Boolean,
    val sensacion: String
)

@Composable
fun HomeScreen(
    navController: NavHostController,
    nombreUsuario: String,
    esSupervisor: Boolean,
    historial: HistorialViewModel,
    cuentas: CuentasViewModel
) {

    val sinInternet = recordarSinInternet()
    val registros = historial.registros
    val pendientes = cuentas.pendientes.size

    val weatherVm: WeatherViewModel = viewModel()

    var mostrarDialogoClima by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(sinInternet) {
        if (!sinInternet) {
            weatherVm.actualizarClima()
        }
    }

    val datosApi = weatherVm.clima

    val maxima = datosApi?.daily?.maxima?.firstOrNull()
    val minima = datosApi?.daily?.minima?.firstOrNull()

    val climaActual = InfoClima(
        ciudad = weatherVm.ciudad,

        temperatura = if (sinInternet) {
            "--"
        } else {
            datosApi?.current?.temperatura?.let {
                "${it.toInt()}\u00b0"
            } ?: "--"
        },

        condicion = when {
            sinInternet -> "Sin conexion"
            weatherVm.cargando -> "Actualizando clima..."
            weatherVm.error != null -> "Clima no disponible"
            else -> weatherVm.descripcion(
                datosApi?.current?.weatherCode
            )
        },

        maxMin = if (sinInternet) {
            "Modo Offline"
        } else {
            "Max: ${maxima?.toInt() ?: "--"}\u00b0  Min: ${minima?.toInt() ?: "--"}\u00b0"
        },

        codigo = if (sinInternet) null else datosApi?.current?.weatherCode,
        noche = datosApi?.current?.esDia == 0,
        offline = sinInternet,
        sensacion = if (sinInternet) "--" else
            datosApi?.current?.sensacion?.let {
                "${it.toInt()}\u00b0"
            } ?: "--"
    )

    if (mostrarDialogoClima) {
        VentanaClima(
            vm = weatherVm,
            onCerrar = {
                mostrarDialogoClima = false
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),

        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        Spacer(modifier = Modifier.height(4.dp))

        TarjetaClima(
            info = climaActual,
            onClick = {
                mostrarDialogoClima = true
            }
        )

        if (esSupervisor && pendientes > 0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cuentas pendientes de aprobación: $pendientes", fontSize = 13.sp)

                    TextButton(
                        onClick = {
                            navController.navigate("aprobaciones")
                        }
                    ) {
                        Text("Revisar")
                    }
                }
            }
        }

        // Tarjetas moradas con barra de progreso
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Resultado.entries.forEach { resultado ->
                Contador(
                    resultado = resultado,
                    cantidad = registros.count { it.resultado == resultado },
                    total = registros.size
                )
            }
        }

        Button(
            onClick = {
                navController.navigate("prechequeo")
            },
            colors = ButtonDefaults.buttonColors(containerColor = if (sinInternet) Color(0xFF64748B) else Morado),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Nuevo Pre-chequeo")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Últimos pre-chequeos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            TextButton(
                onClick = {
                    navController.navigate("historial")
                }
            ) {
                Text("Ver todos")
            }
        }

        registros.take(3).forEach { preChequeo ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        navController.navigate("detalle/${preChequeo.id}")
                    }
            ) {
                TarjetaPreChequeo(preChequeo, historial.estadoPorId(preChequeo.id))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun TarjetaClima(
    info: InfoClima,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {

            com.duoc.aquachileapp.ui.components.FondoMeteorologico(
                codigo = info.codigo,
                noche = info.noche,
                offline = info.offline,
                modifier = Modifier.matchParentSize()
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        info.ciudad,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        info.temperatura,
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light
                    )

                    Text(
                        info.condicion,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        "Sensaci\u00f3n ${info.sensacion}",
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        info.maxMin,
                        color = Color.White,
                        fontSize = 11.sp
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        com.duoc.aquachileapp.ui.components.emojiClima(
                            info.codigo,
                            info.noche,
                            info.offline
                        ),
                        fontSize = 54.sp
                    )

                    Text(
                        "Ver pron\u00f3stico",
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun Contador(
    resultado: Resultado,
    cantidad: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    val porcentaje = if (total == 0) 0 else cantidad * 100 / total

    val offline = recordarSinInternet()

    val fondo = Brush.horizontalGradient(
        if (offline) {
            listOf(Color(0xFF475569), Color(0xFF94A3B8))
        } else {
            listOf(Color(0xFF243440), Color(0xFF496879))
        }
    )

    Card(
        modifier = modifier
            .width(220.dp)
            .height(125.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (recordarSinInternet()) Color(0xFF64748B) else Morado)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(fondo)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$cantidad de $total",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.End)
            )
            Text(
                text = resultado.textoEft,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Progreso", color = Color.White, fontSize = 10.sp)
                    Text("$porcentaje%", color = Color.White, fontSize = 10.sp)
                }
                LinearProgressIndicator(
                    progress = { porcentaje / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }
        }
    }
}
