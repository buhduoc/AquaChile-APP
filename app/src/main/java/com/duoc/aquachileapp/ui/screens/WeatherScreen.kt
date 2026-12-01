package com.duoc.aquachileapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.duoc.aquachileapp.viewmodel.WeatherViewModel
import com.duoc.aquachileapp.ui.components.recordarSinInternet
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AzulClima = Color(0xFF45698F)
private val OscuroClima = Color(0xFF243440)
private val FondoClima = Color(0xFFEFF5FA)

@Composable
fun VentanaClima(
    vm: WeatherViewModel,
    onCerrar: () -> Unit
) {

    val sinInternet = recordarSinInternet()
    val actual = vm.clima?.current
    val diario = vm.clima?.daily

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            color = FondoClima,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Clima y pron\u00f3stico",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = OscuroClima,
                        modifier = Modifier.weight(1f)
                    )

                    TextButton(
                        onClick = onCerrar
                    ) {
                        Text("Cerrar")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    OutlinedTextField(
                        value = vm.consulta,
                        onValueChange = vm::buscarCiudad,
                        label = { Text("Buscar ciudad de Chile") },
                        placeholder = { Text("Ej. Calbuco, Castro") },
                        singleLine = true,
                        enabled = !sinInternet,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (vm.buscando) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    vm.errorBusqueda?.let {
                        Text(it, color = Color(0xFFB91C1C))
                    }

                    if (
                        vm.consulta.trim().length >= 2 &&
                        !vm.buscando &&
                        vm.resultados.isEmpty() &&
                        vm.errorBusqueda == null
                    ) {
                        Text("No se encontraron ciudades")
                    }

                    vm.resultados.forEach { lugar ->

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.seleccionarCiudad(lugar)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    lugar.name,
                                    fontWeight = FontWeight.Bold,
                                    color = OscuroClima
                                )

                                Text(
                                    listOfNotNull(
                                        lugar.admin1,
                                        lugar.country
                                    ).joinToString(", "),
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }

                    if (sinInternet) {
                        Surface(
                            color = Color(0xFFE2E8F0),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "Modo Offline. No es posible actualizar el clima.",
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (vm.cargando) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    vm.error?.let {
                        Text(it, color = Color(0xFFB91C1C))
                    }

                    Surface(
                        color = Color(0xFF243F59),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    vm.ciudad,
                                    fontSize = 19.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    "${actual?.temperatura?.toInt() ?: "--"} \u00b0C",
                                    fontSize = 42.sp,
                                    color = Color.White
                                )

                                Text(
                                    vm.descripcion(actual?.weatherCode),
                                    color = Color.White
                                )

                                Text(
                                    "Sensaci\u00f3n: ${actual?.sensacion?.toInt() ?: "--"} \u00b0C",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 13.sp
                                )
                            }

                            Text(
                                vm.simbolo(actual?.weatherCode),
                                fontSize = 48.sp
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DatoClima(
                            "Viento",
                            "${actual?.viento?.toInt() ?: "--"} km/h",
                            Modifier.weight(1f)
                        )

                        DatoClima(
                            "Humedad",
                            "${actual?.humedad ?: "--"}%",
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DatoClima(
                            "Prob. lluvia hoy",
                            "${diario?.precipitacion?.firstOrNull() ?: "--"}%",
                            Modifier.weight(1f)
                        )

                        DatoClima(
                            "Direcci\u00f3n",
                            vm.direccion(actual?.direccionViento),
                            Modifier.weight(1f)
                        )
                    }

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Pron\u00f3stico de 7 d\u00edas",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = OscuroClima
                            )

                            diario?.time.orEmpty()
                                .take(7)
                                .forEachIndexed { index, fecha ->

                                    HorizontalDivider()

                                    val dia = if (index == 0) {
                                        "Hoy"
                                    } else {
                                        runCatching {
                                            LocalDate.parse(fecha).format(
                                                DateTimeFormatter.ofPattern(
                                                    "EEEE dd",
                                                    Locale("es", "CL")
                                                )
                                            ).replaceFirstChar {
                                                it.uppercase()
                                            }
                                        }.getOrDefault(fecha)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                dia,
                                                fontWeight = FontWeight.Medium
                                            )

                                            Text(
                                                "Lluvia: ${diario?.precipitacion?.getOrNull(index) ?: "--"}%",
                                                fontSize = 11.sp,
                                                color = AzulClima
                                            )
                                        }

                                        Text(
                                            vm.simbolo(
                                                diario?.codigos?.getOrNull(index)
                                            ),
                                            fontSize = 25.sp
                                        )

                                        Spacer(Modifier.width(12.dp))

                                        Text(
                                            "${diario?.minima?.getOrNull(index)?.toInt() ?: "--"}\u00b0 / " +
                                            "${diario?.maxima?.getOrNull(index)?.toInt() ?: "--"}\u00b0",
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                            if (diario?.time.isNullOrEmpty()) {
                                Text("Pronostico no disponible")
                            }
                        }
                    }

                    actual?.time?.let {
                        Text(
                            "Datos meteorologicos: $it",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }

                    Text(
                        "Fuente: Open-Meteo. Informacion referencial. No determina el estado oficial del puerto ni autoriza inmersiones.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )

                    Button(
                        onClick = vm::actualizarClima,
                        enabled = !sinInternet && !vm.cargando,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AzulClima
                        )
                    ) {
                        Text("Actualizar clima")
                    }
                }
            }
        }
    }
}

@Composable
private fun DatoClima(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(95.dp),
        color = Color.White,
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                titulo,
                fontSize = 12.sp,
                color = Color.Gray
            )

            Text(
                valor,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = OscuroClima
            )
        }
    }
}