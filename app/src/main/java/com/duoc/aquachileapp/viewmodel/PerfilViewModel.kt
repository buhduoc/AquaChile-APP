package com.duoc.aquachileapp.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.aquachileapp.data.Remote.*
import com.duoc.aquachileapp.model.Usuario
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

class PerfilViewModel : ViewModel() {

    var cargando by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var mensaje by mutableStateOf<String?>(null)
        private set

    var disponibilidad by mutableStateOf<BuzoResumenDto?>(null)
        private set

    fun cargar(onActualizar: (Usuario) -> Unit) {

        if (cargando) return

        disponibilidad = null
        error = null
        mensaje = null

        val sesion = SesionSegura.capturarSesion() ?: return
        val (token, usuario) = sesion

        cargando = true

        viewModelScope.launch {
            try {
                val api = RetrofitClient.apiConToken(token)
                val perfil = api.obtenerPerfil().toUsuario()

                if (SesionSegura.token != token ||
                    perfil.id != usuario.id) return@launch

                SesionSegura.guardar(token, perfil)
                onActualizar(perfil)

                if (!perfil.esSupervisor) {
                    val buzos = api.listarBuzos()

                    if (SesionSegura.token == token) {
                        disponibilidad = buzos.firstOrNull {
                            it.id == perfil.id
                        }
                    }
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "No se pudo actualizar el perfil"
            } finally {
                cargando = false
            }
        }
    }

    fun guardar(
        datos: PerfilEdicionDto,
        onActualizar: (Usuario) -> Unit
    ) {
        if (cargando) return

        val sesion = SesionSegura.capturarSesion() ?: return
        val (token, usuario) = sesion

        error = null
        mensaje = null
        cargando = true

        viewModelScope.launch {
            try {
                val perfil = RetrofitClient
                    .apiConToken(token)
                    .guardarPerfil(datos)
                    .toUsuario()

                if (SesionSegura.token != token ||
                    perfil.id != usuario.id) return@launch

                SesionSegura.guardar(token, perfil)
                onActualizar(perfil)

                mensaje = "Cambios guardados correctamente"

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "No se pudieron guardar los cambios"
            } finally {
                cargando = false
            }
        }
    }
}