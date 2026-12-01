package com.duoc.aquachileapp.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.aquachileapp.data.Remote.*
import com.duoc.aquachileapp.repository.WeatherRepository
import kotlinx.coroutines.*

class WeatherViewModel : ViewModel() {

    private val repository = WeatherRepository()

    private var trabajoClima: Job? = null
    private var trabajoBusqueda: Job? = null

    var clima by mutableStateOf<WeatherResponseDto?>(null)
        private set

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var ciudad by mutableStateOf("Puerto Montt")
        private set

    var consulta by mutableStateOf("")
        private set

    var resultados by mutableStateOf<List<CiudadClimaDto>>(emptyList())
        private set

    var buscando by mutableStateOf(false)
        private set

    var errorBusqueda by mutableStateOf<String?>(null)
        private set

    private var latitud = -41.4693
    private var longitud = -72.9424

    fun buscarCiudad(texto: String) {

        consulta = texto
        trabajoBusqueda?.cancel()
        resultados = emptyList()
        errorBusqueda = null
        buscando = false

        if (texto.trim().length < 2) return

        trabajoBusqueda = viewModelScope.launch {

            buscando = true

            try {
                delay(400)

                resultados = repository.buscarCiudades(
                    texto.trim()
                )

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorBusqueda = "No se pudieron buscar ciudades"
            } finally {
                buscando = false
            }
        }
    }

    fun seleccionarCiudad(item: CiudadClimaDto) {

        trabajoBusqueda?.cancel()

        consulta = ""
        resultados = emptyList()
        buscando = false
        errorBusqueda = null

        ciudad = item.name
        latitud = item.latitude
        longitud = item.longitude

        actualizarClima()
    }

    fun cargarClima(centro: String) {

        ciudad = centro.removePrefix("Centro ")

        val coordenadas = when {
            centro.contains("Calbuco", true) ->
                Pair(-41.7680, -73.1273)

            centro.contains("Hornopir", true) ->
                Pair(-41.9694, -72.4730)

            centro.contains("Osorno", true) ->
                Pair(-40.5739, -73.1335)

            else ->
                Pair(-41.4693, -72.9424)
        }

        latitud = coordenadas.first
        longitud = coordenadas.second

        actualizarClima()
    }

    fun actualizarClima() {

        trabajoClima?.cancel()

        clima = null
        error = null
        cargando = true

        val lat = latitud
        val lon = longitud

        trabajoClima = viewModelScope.launch {

            try {
                clima = repository.obtenerClima(lat, lon)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "No se pudo obtener el clima"
            } finally {
                cargando = false
            }
        }
    }

    fun descripcion(codigo: Int?): String {

        return when (codigo) {
            0 -> "Despejado"
            1 -> "Mayormente Despejado"
            2 -> "Parcialmente Nublado"
            3 -> "Nublado"
            45, 48 -> "Niebla"
            51, 53, 55 -> "Llovizna"
            56, 57 -> "Llovizna helada"
            61, 63, 65 -> "Lluvia"
            66, 67 -> "Lluvia helada"
            71, 73, 75, 77 -> "Nieve"
            80, 81, 82 -> "Chubascos"
            85, 86 -> "Chubascos de nieve"
            95, 96, 99 -> "Tormenta"
            else -> "Condici\u00f3n Variable"
        }
    }

    fun direccion(grados: Int?): String {

        if (grados == null) return "--"

        val puntos = listOf(
            "Norte", "Noreste", "Este",
            "Sureste", "Sur", "Suroeste",
            "Oeste", "Noroeste"
        )

        return puntos[
            ((grados.coerceIn(0, 360) + 22.5) / 45)
                .toInt() % 8
        ]
    }

    fun simbolo(codigo: Int?): String {

        return when (codigo) {
            0 -> "\u2600"
            1, 2 -> "\u26C5"
            3 -> "\u2601"
            45, 48 -> "\uD83C\uDF2B"
            51, 53, 55, 56, 57,
            61, 63, 65, 66, 67,
            80, 81, 82 -> "\uD83C\uDF27"
            71, 73, 75, 77, 85, 86 -> "\u2744"
            95, 96, 99 -> "\u26C8"
            else -> "--"
        }
    }
}