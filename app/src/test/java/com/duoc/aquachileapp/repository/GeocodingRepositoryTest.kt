package com.duoc.aquachileapp.repository

import com.duoc.aquachileapp.data.Remote.*
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import java.io.IOException

class GeocodingRepositoryTest {

    private lateinit var api: GeocodingApi
    private lateinit var repository: WeatherRepository

    @Before
    fun preparar() {
        api = mockk()

        mockkObject(GeocodingClient)

        every { GeocodingClient.api } returns api

        repository = WeatherRepository()
    }

    @After
    fun limpiar() {
        unmockkObject(GeocodingClient)
    }

    @Test
    fun buscarCiudadesCorrectamente() = runTest {
        val ciudad = CiudadClimaDto(
            1L, "Calbuco", -41.7680, -73.1273,
            "Chile", "Los Lagos"
        )

        coEvery { api.buscar("Calbuco") } returns
            GeocodingResponse(listOf(ciudad))

        assertEquals(
            listOf(ciudad),
            repository.buscarCiudades("Calbuco")
        )

        coVerify(exactly = 1) { api.buscar("Calbuco") }
    }

    @Test
    fun respuestaSinResultados() = runTest {
        coEvery { api.buscar("Inexistente") } returns
            GeocodingResponse(emptyList())

        assertTrue(
            repository.buscarCiudades("Inexistente").isEmpty()
        )
    }

    @Test
    fun respuestaNulaDevuelveListaVacia() = runTest {
        coEvery { api.buscar("Inexistente") } returns
            GeocodingResponse(null)

        assertTrue(
            repository.buscarCiudades("Inexistente").isEmpty()
        )
    }

    @Test
    fun errorDeConexionSePropaga() = runTest {
        val error = IOException("Sin conexion")

        coEvery { api.buscar("Calbuco") } throws error

        try {
            repository.buscarCiudades("Calbuco")
            fail("Se esperaba IOException")
        } catch (e: IOException) {
            assertSame(error, e)
        }
    }
}