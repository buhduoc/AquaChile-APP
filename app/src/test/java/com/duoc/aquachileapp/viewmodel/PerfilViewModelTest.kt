package com.duoc.aquachileapp.viewmodel

import com.duoc.aquachileapp.data.Remote.*
import com.duoc.aquachileapp.model.Usuario
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    private lateinit var api: ApiService

    private val perfil = PerfilDto(
        id = 7L,
        nombre = "Buzo Prueba",
        rol = "Buzo",
        rut = "123",
        correo = "buzo@example.com",
        telefono = "456",
        edad = 32,
        pesoKg = 76.0,
        alturaCm = 178.0,
        examenPreocupacionalVigente = true,
        testEsfuerzoVigente = true,
        puntajeEscuelaCalbuco = 90
    )

    private val usuario = perfil.toUsuario()

    private val edicion = PerfilEdicionDto(
        nombre = "Nombre actualizado",
        correo = "nuevo@example.com",
        telefono = "789",
        edad = 33,
        pesoKg = 78.0,
        alturaCm = 178.0,
        examenPreocupacionalVigente = true,
        testEsfuerzoVigente = true,
        puntajeEscuelaCalbuco = 95
    )

    @Before
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())

        api = mockk()

        mockkObject(RetrofitClient, SesionSegura)

        every {
            RetrofitClient.apiConToken("token-prueba")
        } returns api

        every {
            SesionSegura.capturarSesion()
        } returns Pair("token-prueba", usuario)

        every {
            SesionSegura.token
        } returns "token-prueba"

        every {
            SesionSegura.guardar(any(), any())
        } just Runs
    }

    @After
    fun cleanup() {
        unmockkObject(RetrofitClient, SesionSegura)
        Dispatchers.resetMain()
    }

    @Test
    fun cargarPerfilCorrectamente() = runTest {
        coEvery { api.obtenerPerfil() } returns perfil
        coEvery { api.listarBuzos() } returns emptyList()

        val vm = PerfilViewModel()
        var resultado: Usuario? = null

        vm.cargar { resultado = it }

        assertTrue(vm.cargando)

        advanceUntilIdle()

        assertEquals(usuario, resultado)
        assertNull(vm.error)
        assertFalse(vm.cargando)
        assertNull(vm.disponibilidad)

        verify(exactly = 1) {
            SesionSegura.guardar("token-prueba", usuario)
        }
    }

    @Test
    fun cargarDisponibilidad() = runTest {
        val buzo = mockk<BuzoResumenDto>()

        every { buzo.id } returns 7L

        coEvery { api.obtenerPerfil() } returns perfil
        coEvery { api.listarBuzos() } returns listOf(buzo)

        val vm = PerfilViewModel()

        vm.cargar {}

        advanceUntilIdle()

        assertEquals(buzo, vm.disponibilidad)
        assertNull(vm.error)
        assertFalse(vm.cargando)
    }

    @Test
    fun cargarSupervisorSinConsultarBuzos() = runTest {
        coEvery {
            api.obtenerPerfil()
        } returns perfil.copy(rol = "Supervisor")

        val vm = PerfilViewModel()

        vm.cargar {}

        advanceUntilIdle()

        assertNull(vm.error)
        assertFalse(vm.cargando)

        coVerify(exactly = 0) {
            api.listarBuzos()
        }
    }

    @Test
    fun errorAlCargarPerfil() = runTest {
        coEvery {
            api.obtenerPerfil()
        } throws java.io.IOException()

        val vm = PerfilViewModel()

        vm.cargar { fail("No debe actualizar") }

        advanceUntilIdle()

        assertNotNull(vm.error)
        assertFalse(vm.cargando)
        assertNull(vm.disponibilidad)

        verify(exactly = 0) {
            SesionSegura.guardar(any(), any())
        }
    }

    @Test
    fun guardarPerfilCorrectamente() = runTest {
        val actualizado = perfil.copy(
            nombre = edicion.nombre,
            correo = edicion.correo,
            telefono = edicion.telefono,
            edad = edicion.edad,
            pesoKg = edicion.pesoKg,
            puntajeEscuelaCalbuco = edicion.puntajeEscuelaCalbuco
        )

        coEvery {
            api.guardarPerfil(edicion)
        } returns actualizado

        val vm = PerfilViewModel()
        var resultado: Usuario? = null

        vm.guardar(edicion) { resultado = it }

        assertTrue(vm.cargando)

        advanceUntilIdle()

        assertEquals(actualizado.toUsuario(), resultado)
        assertEquals(
            "Cambios guardados correctamente",
            vm.mensaje
        )
        assertNull(vm.error)
        assertFalse(vm.cargando)

        verify(exactly = 1) {
            SesionSegura.guardar(
                "token-prueba",
                actualizado.toUsuario()
            )
        }
    }

    @Test
    fun errorAlGuardarPerfil() = runTest {
        coEvery {
            api.guardarPerfil(edicion)
        } throws java.io.IOException()

        val vm = PerfilViewModel()

        vm.guardar(edicion) {
            fail("No debe confirmar el guardado")
        }

        advanceUntilIdle()

        assertNotNull(vm.error)
        assertNull(vm.mensaje)
        assertFalse(vm.cargando)

        verify(exactly = 0) {
            SesionSegura.guardar(any(), any())
        }
    }

    @Test
    fun sinSesionNoRealizaPeticiones() = runTest {
        every {
            SesionSegura.capturarSesion()
        } returns null

        val vm = PerfilViewModel()

        vm.cargar { fail("No hay sesion") }

        vm.guardar(edicion) {
            fail("No hay sesion")
        }

        advanceUntilIdle()

        assertFalse(vm.cargando)

        coVerify(exactly = 0) {
            api.obtenerPerfil()
        }

        coVerify(exactly = 0) {
            api.guardarPerfil(any())
        }
    }

    @Test
    fun descartaRespuestaDeOtraSesion() = runTest {
        coEvery { api.obtenerPerfil() } returns perfil

        every {
            SesionSegura.token
        } returns "otro-token"

        val vm = PerfilViewModel()

        vm.cargar {
            fail("No debe actualizar otra sesion")
        }

        advanceUntilIdle()

        assertFalse(vm.cargando)

        verify(exactly = 0) {
            SesionSegura.guardar(any(), any())
        }
    }
}