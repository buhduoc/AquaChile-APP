package com.duoc.aquachileapp.viewmodel

import android.content.Context
import android.content.SharedPreferences
import com.duoc.aquachileapp.model.*
import com.duoc.aquachileapp.domain.EstadoPuerto
import com.duoc.aquachileapp.data.Remote.*
import io.mockk.*
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.Assert.*

class NuevoViewModelTest {

    private suspend fun verificarCatalogo(vm: NuevoViewModel) {
        val contexto = mockk<Context>()
        val preferencias = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()
        val api = mockk<ApiService>()

        val usuario = Usuario(
            "Supervisor", "Supervisor",
            "123", "test@test.cl", "456",
            id = 10L
        )

        mockkObject(SesionSegura, RetrofitClient)

        try {
            every { SesionSegura.capturarSesion() } returns
                ("token-test" to usuario)

            every { SesionSegura.token } returns "token-test"
            every { RetrofitClient.apiConToken(any()) } returns api

            every {
                contexto.getSharedPreferences(any(), any())
            } returns preferencias

            every {
                preferencias.getString(any(), any())
            } returns "[]"

            every { preferencias.edit() } returns editor
            every { editor.putString(any(), any()) } returns editor
            every { editor.apply() } just Runs

            coEvery { api.listarBuzos() } returns listOf(
                BuzoResumenDto(
                    id = 1L,
                    nombre = "Buzo",
                    habilitado = true,
                    disponibilidad = "DISPONIBLE",
                    ultimaInmersion = "2025-01-01T12:00:00Z",
                    historialVerificado = true
                ),
                BuzoResumenDto(
                    id = 2L,
                    nombre = "Emergencia",
                    habilitado = true,
                    disponibilidad = "DISPONIBLE",
                    ultimaInmersion = "2025-01-01T12:00:00Z",
                    historialVerificado = true
                )
            )

            vm.cargarBuzos(contexto)

            assertTrue(vm.catalogoVerificado)

        } finally {
            unmockkObject(SesionSegura, RetrofitClient)
        }
    }

    private suspend fun prepararEft(vm: NuevoViewModel) {
        verificarCatalogo(vm)

        vm.seleccionarPrincipal(vm.buzosRegistrados.first())
        vm.seleccionarEmergencia(vm.buzosRegistrados.last())

        vm.profundidadMetros = "20"
        vm.astVigente = true
        vm.estadoPuerto = EstadoPuerto.ABIERTO
        vm.examenPreocupacionalVigente = true
        vm.testEsfuerzoVigente = true
        vm.puntajeEscuelaCalbuco = "90"
        vm.edad = "35"
        vm.pesoKg = "70"
        vm.alturaCm = "175"

        assertFalse(vm.evaluacionEft.bloqueado)
    }

    private fun listo() = NuevoViewModel().apply {
        centro = "Centro"
        buzo = "Buzo"
        supervisor = "Supervisor"

        items.indices.forEach {
            cambiarEstado(it, Estado.CUMPLE)
        }
    }

    @Test
    fun validacionesFormulario() = runTest {
        val vm = NuevoViewModel()

        assertNull(vm.crear())
        assertTrue(vm.error.orEmpty().contains("Profundidad"))

        prepararEft(vm)

        assertNull(vm.crear())
        assertEquals(
            "Completa el centro, el buzo y el supervisor",
            vm.error
        )

        vm.centro = "Centro"
        vm.buzo = "Buzo"
        vm.supervisor = "Supervisor"

        assertNull(vm.crear())
        assertTrue(vm.error.orEmpty().contains("checklist"))

        vm.items.indices.forEach {
            vm.cambiarEstado(it, Estado.CUMPLE)
        }

        vm.cambiarEstado(0, Estado.NO_CUMPLE)

        assertNull(vm.crear())
        assertTrue(vm.error.orEmpty().contains("justifique"))

        vm.observaciones = "Falla"
        assertTrue(vm.validacion.estaBloqueado)
        assertNull(vm.crear())
        assertTrue(vm.error.orEmpty().contains("bloqueada"))

        vm.cambiarEstado(0, Estado.CUMPLE)
        vm.sistolica = "x"

        assertNull(vm.crear())
        assertTrue(vm.error.orEmpty().contains("Completa"))

        vm.sistolica = "120"
        vm.saturacion = "101"

        assertNull(vm.crear())
        assertEquals("Valores de salud fuera de rango", vm.error)
    }

    @Test
    fun crearEditarLimpiar() = runTest {
        val vm = listo()
        prepararEft(vm)

        vm.cambiarObservacion(0, "Revisado")
        vm.agregarFotoItem(0, "foto")
        vm.marcarAlerta("Alerta")

        val creado = vm.crear()

        assertNotNull(vm.error, creado)

        val p = requireNotNull(creado).copy(id = 9)

        assertEquals("Buzo", p.buzo)
        assertEquals(listOf("foto"), p.fotos)

        val otro = NuevoViewModel()
        otro.cargarParaEditar(p)

        assertEquals(9, otro.idEnEdicion)

        // No permite editar con disponibilidad antigua.
        assertNull(otro.crear())

        verificarCatalogo(otro)

        assertEquals(p, otro.crear())

        otro.limpiar()

        assertNull(otro.idEnEdicion)
        assertTrue(otro.fotos.isEmpty())
        assertTrue(otro.alertas.isEmpty())
        assertEquals(CHECKLIST, otro.items.toList())
        assertFalse(otro.catalogoVerificado)
    }

    @Test
    fun fotosYAlertas() {
        val vm = listo()
        val id = vm.evidenciasEquipos.first().idEquipo

        vm.adjuntarFotoEquipo(id, "equipo")
        vm.adjuntarFotoEquipo(id, "equipo")

        assertEquals(listOf("equipo"), vm.fotos.toList())

        vm.eliminarFotoEquipo(id)
        assertTrue(vm.fotos.isEmpty())

        vm.eliminarFotoEquipo(id)
        vm.adjuntarFotoEquipo("inexistente", "x")
        vm.eliminarFotoEquipo("inexistente")

        vm.agregarFotoItem(0, "a")
        vm.agregarFotoItem(0, "a")
        vm.agregarFotoItem(1, "a")

        vm.eliminarFotoItem(0, 0)
        assertTrue("a" in vm.fotos)

        vm.eliminarFotoItem(1, 0)
        assertFalse("a" in vm.fotos)

        vm.eliminarFotoItem(-1, 0)
        vm.eliminarFotoItem(0, 99)

        vm.marcarAlerta("A")
        assertEquals(NivelSalud.ATENCION, vm.salud)

        vm.marcarAlerta("A")
        assertEquals(NivelSalud.NORMAL, vm.salud)
    }

    @Test
    fun perfilYSalud() {
        val vm = NuevoViewModel()

        vm.prepararDatos(null)
        assertEquals("Centro Puerto Montt", vm.centro)

        val u = Usuario(
            "Persona","Buzo","123","a@b.cl","456",
            35,70.0,175.0,true,true,90,id=1L
        )

        vm.prepararDatos(u)

        assertEquals("Persona", vm.buzo)
        assertEquals("35", vm.edad)
        assertEquals("1", vm.buzoPrincipalId)

        vm.prepararDatos(
            u.copy(nombre="Otro", rol="Supervisor")
        )

        assertEquals("Otro", vm.supervisor)

        vm.sistolica = "x"
        assertNull(vm.salud)

        vm.sistolica = "120"
        vm.diastolica = "x"
        assertNull(vm.salud)

        vm.diastolica = "80"
        vm.saturacion = "x"
        assertNull(vm.salud)

        vm.edad = "x"
        vm.pesoKg = "x"
        vm.alturaCm = "x"
        vm.puntajeEscuelaCalbuco = "x"

        assertNull(vm.crear())

        assertEquals(
            "Completa correctamente los datos del perfil",
            vm.error
        )
    }

    @Test
    fun guardadoOfflineNoAprueba() {
        val vm = listo()

        assertNull(vm.crear())

        val pendiente = vm.crear(soloLocal = true)

        assertNotNull(pendiente)
        assertEquals("BLOQUEADO", pendiente?.resultadoEft)
    }

    @Test
    fun profundidadExigeFotografia() = runTest {
        val vm = listo()
        prepararEft(vm)

        vm.profundidadMetros = "25"

        assertNull(vm.crear())

        vm.adjuntarFotoEquipo(
            vm.evidenciasEquipos.first().idEquipo,
            "foto-equipo"
        )

        assertNotNull(vm.error, vm.crear())
    }

    @Test
    fun puertoCerradoBloquea() = runTest {
        val vm = listo()
        prepararEft(vm)

        vm.estadoPuerto = EstadoPuerto.CERRADO

        assertNull(vm.crear())
        assertTrue(vm.evaluacionEft.bloqueado)
    }
}