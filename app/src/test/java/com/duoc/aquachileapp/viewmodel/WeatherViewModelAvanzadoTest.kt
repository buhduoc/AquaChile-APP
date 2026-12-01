package com.duoc.aquachileapp.viewmodel

import com.duoc.aquachileapp.data.Remote.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelAvanzadoTest {

    private lateinit var api: WeatherApiService
    private lateinit var geo: GeocodingApi

    private val calbuco = CiudadClimaDto(
        1L, "Calbuco", -41.7680, -73.1273,
        "Chile", "Los Lagos"
    )

    private val castro = CiudadClimaDto(
        2L, "Castro", -42.4800, -73.7620,
        "Chile", "Los Lagos"
    )

    private val respuesta = WeatherResponseDto(
        CurrentWeatherDto(
            temperatura = 14.0,
            weatherCode = 3,
            sensacion = 12.0,
            humedad = 80,
            viento = 15.0,
            direccionViento = 180,
            esDia = 1
        ),
        DailyWeatherDto(
            maxima = listOf(16.0),
            minima = listOf(8.0),
            time = listOf("2026-11-30"),
            codigos = listOf(3),
            precipitacion = listOf(40)
        )
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(StandardTestDispatcher())

        api = mockk()
        geo = mockk()

        mockkObject(WeatherRetrofitClient)
        mockkObject(GeocodingClient)

        every { WeatherRetrofitClient.api } returns api
        every { GeocodingClient.api } returns geo
    }

    @After
    fun limpiar() {
        unmockkObject(WeatherRetrofitClient)
        unmockkObject(GeocodingClient)
        Dispatchers.resetMain()
    }

    @Test
    fun estadoInicial() {
        val vm = WeatherViewModel()

        assertEquals("Puerto Montt", vm.ciudad)
        assertEquals("", vm.consulta)
        assertTrue(vm.resultados.isEmpty())
        assertFalse(vm.buscando)
        assertFalse(vm.cargando)
        assertNull(vm.error)
        assertNull(vm.errorBusqueda)
        assertNull(vm.clima)
    }

    @Test
    fun buscarCiudadCorrectamente() = runTest {
        coEvery { geo.buscar("Calbuco") } returns
            GeocodingResponse(listOf(calbuco))

        val vm = WeatherViewModel()

        vm.buscarCiudad(" Calbuco ")
        runCurrent()

        assertTrue(vm.buscando)

        advanceUntilIdle()

        assertEquals(" Calbuco ", vm.consulta)
        assertEquals(listOf(calbuco), vm.resultados)
        assertFalse(vm.buscando)
        assertNull(vm.errorBusqueda)

        coVerify(exactly = 1) { geo.buscar("Calbuco") }
    }

    @Test
    fun busquedaVaciaOCorta() = runTest {
        val vm = WeatherViewModel()

        for (texto in listOf("", " ", "C", " C ")) {
            vm.buscarCiudad(texto)
            advanceUntilIdle()

            assertTrue(vm.resultados.isEmpty())
            assertFalse(vm.buscando)
            assertNull(vm.errorBusqueda)
        }

        coVerify(exactly = 0) { geo.buscar(any()) }
    }

    @Test
    fun busquedaSinResultados() = runTest {
        coEvery { geo.buscar("Inexistente") } returns
            GeocodingResponse(emptyList())

        val vm = WeatherViewModel()

        vm.buscarCiudad("Inexistente")
        advanceUntilIdle()

        assertTrue(vm.resultados.isEmpty())
        assertFalse(vm.buscando)
        assertNull(vm.errorBusqueda)
    }

    @Test
    fun busquedaConRespuestaNula() = runTest {
        coEvery { geo.buscar("Inexistente") } returns
            GeocodingResponse(null)

        val vm = WeatherViewModel()

        vm.buscarCiudad("Inexistente")
        advanceUntilIdle()

        assertTrue(vm.resultados.isEmpty())
        assertFalse(vm.buscando)
        assertNull(vm.errorBusqueda)
    }

    @Test
    fun busquedaSinConexionYRecuperacion() = runTest {
        coEvery { geo.buscar("Calbuco") } throws
            IOException("Sin conexion")

        val vm = WeatherViewModel()

        vm.buscarCiudad("Calbuco")
        advanceUntilIdle()

        assertEquals(
            "No se pudieron buscar ciudades",
            vm.errorBusqueda
        )
        assertFalse(vm.buscando)
        assertTrue(vm.resultados.isEmpty())

        coEvery { geo.buscar("Calbuco") } returns
            GeocodingResponse(listOf(calbuco))

        vm.buscarCiudad("Calbuco")
        advanceUntilIdle()

        assertNull(vm.errorBusqueda)
        assertEquals(listOf(calbuco), vm.resultados)
    }

    @Test
    fun cancelarBusquedaAnterior() = runTest {
        coEvery { geo.buscar("Castro") } returns
            GeocodingResponse(listOf(castro))

        val vm = WeatherViewModel()

        vm.buscarCiudad("Calbuco")
        runCurrent()

        assertTrue(vm.buscando)

        vm.buscarCiudad("Castro")
        advanceUntilIdle()

        assertEquals(listOf(castro), vm.resultados)
        assertFalse(vm.buscando)
        assertNull(vm.errorBusqueda)

        coVerify(exactly = 0) { geo.buscar("Calbuco") }
        coVerify(exactly = 1) { geo.buscar("Castro") }
    }

    @Test
    fun seleccionarCiudadActualizaClima() = runTest {
        coEvery { geo.buscar("Calbuco") } returns
            GeocodingResponse(listOf(calbuco))

        coEvery {
            api.obtenerClima(calbuco.latitude, calbuco.longitude)
        } returns respuesta

        val vm = WeatherViewModel()

        vm.buscarCiudad("Calbuco")
        advanceUntilIdle()

        vm.seleccionarCiudad(calbuco)
        advanceUntilIdle()

        assertEquals("Calbuco", vm.ciudad)
        assertEquals("", vm.consulta)
        assertTrue(vm.resultados.isEmpty())
        assertFalse(vm.buscando)
        assertNull(vm.errorBusqueda)
        assertEquals(respuesta, vm.clima)
        assertFalse(vm.cargando)

        coVerify(exactly = 1) {
            api.obtenerClima(calbuco.latitude, calbuco.longitude)
        }
    }

    @Test
    fun actualizarClimaMantieneCiudad() = runTest {
        coEvery {
            api.obtenerClima(castro.latitude, castro.longitude)
        } returns respuesta

        val vm = WeatherViewModel()

        vm.seleccionarCiudad(castro)
        advanceUntilIdle()

        val nuevaRespuesta = respuesta.copy(
            current = respuesta.current?.copy(
                temperatura = 18.0
            )
        )

        coEvery {
            api.obtenerClima(castro.latitude, castro.longitude)
        } returns nuevaRespuesta

        vm.actualizarClima()

        assertTrue(vm.cargando)
        assertNull(vm.clima)

        advanceUntilIdle()

        assertEquals("Castro", vm.ciudad)
        assertEquals(nuevaRespuesta, vm.clima)
        assertFalse(vm.cargando)
        assertNull(vm.error)

        coVerify(exactly = 2) {
            api.obtenerClima(castro.latitude, castro.longitude)
        }
    }

    @Test
    fun climaSinConexionYRecuperacion() = runTest {
        coEvery {
            api.obtenerClima(any(), any())
        } throws IOException("Sin conexion")

        val vm = WeatherViewModel()

        vm.actualizarClima()
        advanceUntilIdle()

        assertNull(vm.clima)
        assertFalse(vm.cargando)
        assertEquals("No se pudo obtener el clima", vm.error)

        coEvery {
            api.obtenerClima(any(), any())
        } returns respuesta

        vm.actualizarClima()
        advanceUntilIdle()

        assertEquals(respuesta, vm.clima)
        assertNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun cancelarActualizacionAnterior() = runTest {
        coEvery {
            api.obtenerClima(-41.4693, -72.9424)
        } coAnswers {
            delay(5000)
            respuesta
        }

        coEvery {
            api.obtenerClima(castro.latitude, castro.longitude)
        } returns respuesta

        val vm = WeatherViewModel()

        vm.actualizarClima()
        runCurrent()

        vm.seleccionarCiudad(castro)
        advanceUntilIdle()

        assertEquals("Castro", vm.ciudad)
        assertEquals(respuesta, vm.clima)
        assertNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun direccionDelViento() {
        val vm = WeatherViewModel()

        val casos = mapOf(
            0 to "Norte",
            45 to "Noreste",
            90 to "Este",
            135 to "Sureste",
            180 to "Sur",
            225 to "Suroeste",
            270 to "Oeste",
            315 to "Noroeste",
            360 to "Norte",
            -10 to "Norte",
            400 to "Norte"
        )

        for ((grados, esperado) in casos) {
            assertEquals(esperado, vm.direccion(grados))
        }

        assertEquals("--", vm.direccion(null))
    }

    @Test
    fun simbolosMeteorologicos() {
        val vm = WeatherViewModel()

        val casos = listOf(
            listOf(0) to "\u2600",
            listOf(1, 2) to "\u26C5",
            listOf(3) to "\u2601",
            listOf(45, 48) to "\uD83C\uDF2B",
            listOf(
                51, 53, 55, 56, 57,
                61, 63, 65, 66, 67,
                80, 81, 82
            ) to "\uD83C\uDF27",
            listOf(71, 73, 75, 77, 85, 86) to "\u2744",
            listOf(95, 96, 99) to "\u26C8"
        )

        for ((codigos, esperado) in casos) {
            for (codigo in codigos) {
                assertEquals(esperado, vm.simbolo(codigo))
            }
        }

        assertEquals("--", vm.simbolo(null))
        assertEquals("--", vm.simbolo(999))
    }

    @Test
    fun descripcionesAdicionales() {
        val vm = WeatherViewModel()

        for (codigo in listOf(56, 57)) {
            assertEquals("Llovizna helada", vm.descripcion(codigo))
        }

        for (codigo in listOf(66, 67)) {
            assertEquals("Lluvia helada", vm.descripcion(codigo))
        }

        for (codigo in listOf(85, 86)) {
            assertEquals("Chubascos de nieve", vm.descripcion(codigo))
        }
    }

    @Test
    fun cargarCentroEliminaPrefijo() = runTest {
        coEvery {
            api.obtenerClima(-41.7680, -73.1273)
        } returns respuesta

        val vm = WeatherViewModel()

        vm.cargarClima("Centro Calbuco")
        advanceUntilIdle()

        assertEquals("Calbuco", vm.ciudad)
        assertEquals(respuesta, vm.clima)
    }
}