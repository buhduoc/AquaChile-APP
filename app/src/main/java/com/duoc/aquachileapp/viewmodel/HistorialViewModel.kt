package com.duoc.aquachileapp.viewmodel

import android.app.Application
import com.duoc.aquachileapp.data.Remote.SesionSegura
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.aquachileapp.data.Remote.toDto
import com.duoc.aquachileapp.data.Remote.toEvidenciaEquipo
import com.duoc.aquachileapp.data.Remote.toPreChequeo
import com.duoc.aquachileapp.data.local.AppDatabase
import com.duoc.aquachileapp.data.local.toDomain
import com.duoc.aquachileapp.data.local.toEntity
import com.duoc.aquachileapp.model.CHECKLIST
import com.duoc.aquachileapp.model.Estado
import com.duoc.aquachileapp.model.EvidenciaEquipo
import com.duoc.aquachileapp.model.ItemChecklist
import com.duoc.aquachileapp.model.PreChequeo
import com.duoc.aquachileapp.repository.EvidenciaEquipoRepository
import com.duoc.aquachileapp.sync.SyncManager
import com.duoc.aquachileapp.repository.PreChequeoRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.duoc.aquachileapp.model.Usuario
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalCoroutinesApi::class)
class HistorialViewModel(application: Application) : AndroidViewModel(application) {



    // ROOM
    private val dao =
        AppDatabase
            .obtenerInstancia(application)
            .preChequeoDao()


    // API / SPRING BOOT

    private val repository = PreChequeoRepository()
    private val evidenciaRepository = EvidenciaEquipoRepository()




    // ESTADOS


    val registros =
        mutableStateListOf<PreChequeo>()

    private val estadosRoom = androidx.compose.runtime.mutableStateMapOf<Int, String>()

    fun estadoPorId(id: Int): String? = estadosRoom[id]


    val evidenciasServidor = mutableStateListOf<EvidenciaEquipo>()

    var evidenciasConsultadas by mutableStateOf(false)
        private set
    var cargandoServidor by mutableStateOf(false)
        private set


    var errorServidor by mutableStateOf<String?>(null)
        private set


    var centro by mutableStateOf("")
    var buzo by mutableStateOf("")


    private val usuarioHistorial =
        MutableStateFlow<Usuario?>(SesionSegura.usuario)

    fun cambiarUsuario(usuario: Usuario?) {
        registros.clear()
        estadosRoom.clear()
        evidenciasServidor.clear()
        evidenciasConsultadas = false
        errorServidor = null
        usuarioHistorial.value = usuario
    }

    // INICIO

    init {

        // Observar Room continuamente
        viewModelScope.launch {

            usuarioHistorial.flatMapLatest { usuario ->
                when {
                    usuario?.id == null -> flowOf(emptyList())
                    usuario.esSupervisor -> dao.obtenerTodos()
                    else -> dao.obtenerPorUsuario(usuario.id)
                }
            }
                .collectLatest { entities ->

                    estadosRoom.clear()
                    entities.forEach { estadosRoom[it.id] = it.estadoSincronizacion }
                    registros.clear()

                    registros.addAll(
                        entities.map {
                            it.toDomain()
                        }
                    )
                }
        }


        // Descarga automatica pausada hasta implementar una fusion segura
        // entre IDs locales y IDs del servidor.
        // cargarDesdeServidor()

        // Reintenta los registros pendientes al abrir el historial.
        SyncManager.programar(application)
    }


    // GET - SPRING BOOT → ROOM → ANDROID

    fun cargarDesdeServidor() {
        val sesionDescarga = SesionSegura.capturarSesion()
            ?: return

        val usuario = sesionDescarga.second
        if (usuario.id == null) return

        val repoSeguro = PreChequeoRepository(
            com.duoc.aquachileapp.data.Remote.RetrofitClient
                .apiConToken(sesionDescarga.first)
        )

        viewModelScope.launch {

            cargandoServidor = true

            try {

                val preChequeosRemotos = repoSeguro.listar()

                if (SesionSegura.token != sesionDescarga.first) {
                    return@launch
                }

                preChequeosRemotos.forEach { dto ->

                    if (SesionSegura.token != sesionDescarga.first) {
                        return@launch
                    }

                    if (!usuario.esSupervisor &&
                        dto.creadorUsuarioId != usuario.id) {
                        return@forEach
                    }

                    val idRemoto = dto.id?.toLong()
                        ?: return@forEach

                    val uuidRemoto = dto.uuid
                        ?: return@forEach

                    val existente = dao.obtenerPorUuid(uuidRemoto)
                        ?: dao.obtenerPorIdServidor(idRemoto)

                    if (existente != null &&
                        existente.estadoSincronizacion != "SINCRONIZADO") {
                        return@forEach
                    }

                    if (existente != null &&
                        existente.creadorUsuarioId != dto.creadorUsuarioId) {
                        return@forEach
                    }

                    dao.insertar(
                        dto.toPreChequeo().toEntity().copy(
                            id = existente?.id ?: 0,
                            uuid = uuidRemoto,
                            idServidor = idRemoto,
                            estadoSincronizacion = "SINCRONIZADO",
                            ultimoErrorSincronizacion = null
                        )
                    )
                }


                errorServidor = null


                Log.d(
                    "API_PRECHEQUEO",
                    "PreChequeos cargados desde servidor: ${preChequeosRemotos.size}"
                )


            } catch (e: Exception) {

                /*
                 * Si falla Internet,
                 * Room sigue conservando
                 * el historial local.
                 */

                errorServidor =
                    "No se pudo actualizar desde el servidor"


                Log.e(
                    "API_PRECHEQUEO",
                    "Error GET preChequeos: ${e.message}"
                )


            } finally {

                cargandoServidor = false
            }
        }
    }

    fun guardar(
        items: List<ItemChecklist>,
        supervisor: String,
        observaciones: String = "",
        fotos: List<String> = emptyList()
    ) {

        val fecha = LocalDateTime.now()
            .format(
                DateTimeFormatter.ofPattern(
                    "dd-MM-yyyy HH:mm"
                )
            )

        val nuevoPreChequeo = PreChequeo(

            id = 0,

            centro = centro.ifBlank {
                "Centro Puerto Montt"
            },

            fecha = fecha,

            buzo = buzo.ifBlank {
                "Sin buzo"
            },

            supervisor = supervisor,

            items = items,

            observaciones = observaciones,

            fotos = fotos,

            sistolica = 120,
            diastolica = 80,
            saturacion = 98,

            alertas = emptyList(),

            // Valores normales por defecto
            edad = 35,
            pesoKg = 72.0,
            alturaCm = 175.0,

            examenPreocupacionalVigente = true,
            testEsfuerzoVigente = true,

            puntajeEscuelaCalbuco = 90
        )


        // IMPORTANTE:
        // usamos agregar() y no dao.insertar()
        // para guardar primero en Room.
        agregar(nuevoPreChequeo)


        centro = ""
        buzo = ""
    }


    // GUARDADO OFFLINE-FIRST: ANDROID -> ROOM
    // El envio al backend se implementara despues con WorkManager.
    fun agregar(preChequeo: PreChequeo) {
        val propietario = SesionSegura.usuario

        if (propietario?.id == null) {
            errorServidor = "Debes iniciar sesion nuevamente"
            return
        }
        viewModelScope.launch {
            try {
                val entidad = preChequeo
                    .copy(
                        id = 0,
                        creadorUsuarioId = propietario.id,
                        creadorNombre = propietario.nombre
                    )
                    .toEntity()
                    .copy(
                        estadoSincronizacion = "PENDIENTE",
                        idServidor = null,
                        ultimoErrorSincronizacion = null
                    )

                val idLocal = dao.insertar(entidad)
                // Solo programar despues de confirmar el guardado en Room.
                SyncManager.programar(getApplication())
                errorServidor = null

                Log.d(
                    "OFFLINE_SYNC",
                    "Guardado local ID=$idLocal UUID=${entidad.uuid}"
                )
            } catch (e: Exception) {
                errorServidor = "No se pudo guardar el prechequeo localmente"
                Log.e("OFFLINE_SYNC", "Error guardando en Room", e)
            }
        }
    }



    // BUSCAR PRE-CHEQUEO

    fun buscar(
        id: Int
    ): PreChequeo? {

        return registros.firstOrNull {
            it.id == id
        }
    }

    //ACTUALIZAR PRE_CHEQUEO

    fun actualizar(preChequeo: PreChequeo) {

        val sesionEdicion = SesionSegura.capturarSesion()
            ?: return

        val usuario = sesionEdicion.second
        if (usuario.id == null) return

        viewModelScope.launch {
            try {
                val entidad = dao.obtenerPorId(preChequeo.id)
                    ?: return@launch

                if (!usuario.esSupervisor &&
                    entidad.creadorUsuarioId != usuario.id) {
                    errorServidor = "No tienes permiso para editar este registro"
                    return@launch
                }

                val idRemoto = entidad.idServidor

                if (idRemoto == null ||
                    entidad.estadoSincronizacion != "SINCRONIZADO") {
                    errorServidor = "Debes sincronizar antes de editar"
                    return@launch
                }

                val repoSeguro = PreChequeoRepository(
                    com.duoc.aquachileapp.data.Remote.RetrofitClient
                        .apiConToken(sesionEdicion.first)
                )

                val respuesta = repoSeguro.actualizar(
                    idRemoto,
                    preChequeo.toDto().copy(uuid = entidad.uuid)
                )

                if (SesionSegura.token != sesionEdicion.first) {
                    return@launch
                }

                dao.insertar(
                    respuesta.toPreChequeo().toEntity().copy(
                        id = entidad.id,
                        uuid = entidad.uuid,
                        idServidor = idRemoto,
                        creadorUsuarioId = entidad.creadorUsuarioId,
                        creadorNombre = entidad.creadorNombre,
                        evidenciasEquiposJson = entidad.evidenciasEquiposJson,
                        estadoSincronizacion = "SINCRONIZADO",
                        ultimoErrorSincronizacion = null
                    )
                )

                errorServidor = null

            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                errorServidor = "No se pudo actualizar el pre-chequeo"
                Log.e("API_PRECHEQUEO", "Error actualizando", e)
            }
        }
    }


    //ELIMINAR PRE_CHEQUEO

    fun eliminar(id: Int) {
        viewModelScope.launch {
            try {
                errorServidor = null
                val entidad = dao.obtenerPorId(id)
                if (entidad == null) {
                    errorServidor = "Pre-chequeo no encontrado"
                    return@launch
                }
                val idServidor = entidad.idServidor
                if (entidad.estadoSincronizacion != "SINCRONIZADO" || idServidor == null) {
                    errorServidor = "El pre-chequeo debe sincronizarse antes de eliminarlo"
                    return@launch
                }
                Log.d("API_PRECHEQUEO", "Eliminando ID local=$id, ID servidor=$idServidor")
                repository.eliminar(idServidor)
                dao.eliminarPorId(id)
                Log.d("API_PRECHEQUEO", "Pre-chequeo eliminado correctamente")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: retrofit2.HttpException) {
                errorServidor = "Error al eliminar: HTTP ${e.code()}"
                Log.e("API_PRECHEQUEO", "Error HTTP al eliminar: ${e.code()}", e)
            } catch (e: Exception) {
                errorServidor = "No se pudo eliminar el pre-chequeo"
                Log.e("API_PRECHEQUEO", "Error al eliminar pre-chequeo", e)
            }
        }
    }

    // DELETE - RECIBIENDO OBJETO


    fun eliminar(
        preChequeo: PreChequeo
    ) {

        eliminar(
            preChequeo.id
        )
    }


    //GET DE ID FAENA
    fun cargarEvidencias(
        preChequeoId: Int
    ) {

        viewModelScope.launch {

            // Limpiar evidencias del detalle anterior
            evidenciasServidor.clear()

            evidenciasConsultadas = false

            try {

                val sesionEvidencias = SesionSegura.capturarSesion()
                    ?: return@launch

                val usuario = sesionEvidencias.second
                if (usuario.id == null) return@launch

                val entidad = dao.obtenerPorId(preChequeoId)
                    ?: return@launch

                if (!usuario.esSupervisor &&
                    entidad.creadorUsuarioId != usuario.id) {
                    return@launch
                }

                val idRemoto = entidad.idServidor
                    ?: return@launch

                val repoSeguro = EvidenciaEquipoRepository(
                    com.duoc.aquachileapp.data.Remote.RetrofitClient
                        .apiConToken(sesionEvidencias.first)
                )

                val respuesta = repoSeguro.listarPorFaena(
                    idRemoto.toString()
                )

                if (SesionSegura.token != sesionEvidencias.first) {
                    return@launch
                }

                evidenciasServidor.addAll(
                    respuesta.map {
                        it.toEvidenciaEquipo()
                    }
                )

                evidenciasConsultadas = true

                Log.d(
                    "API_EVIDENCIA",
                    "Evidencias cargadas para faena $preChequeoId: ${respuesta.size}"
                )

            } catch (e: Exception) {

                evidenciasConsultadas = false

                Log.e(
                    "API_EVIDENCIA",
                    "Error cargando evidencias: ${e.message}"
                )
            }
        }
    }

    //ACTUALIZAR EVIDENCIAS EQUIPO

    fun actualizarEvidencia(
        evidencia: EvidenciaEquipo
    ) {

        val id = evidencia.id

        if (id == null) {

            Log.e(
                "API_EVIDENCIA",
                "No se puede actualizar una evidencia sin ID"
            )

            return
        }


        viewModelScope.launch {

            try {

                val idFaena =
                    evidencia.idFaena ?: ""


                val respuesta =
                    evidenciaRepository.actualizar(

                        id,

                        evidencia.toDto(
                            idFaenaServidor = idFaena,

                            responsableDefecto =
                                evidencia.responsable
                                    ?: "Sin responsable"
                        )
                    )


                val actualizada =
                    respuesta.toEvidenciaEquipo()


                val posicion =
                    evidenciasServidor.indexOfFirst {
                        it.id == id
                    }


                if (posicion >= 0) {

                    evidenciasServidor[posicion] =
                        actualizada
                }


                Log.d(
                    "API_EVIDENCIA",
                    "Evidencia actualizada correctamente. ID: $id"
                )


            } catch (e: Exception) {

                Log.e(
                    "API_EVIDENCIA",
                    "Error actualizando evidencia: ${e.message}"
                )
            }
        }
    }

    //ELIMINAR EVIDENCIA EQUIPO

    fun eliminarEvidencia(
        evidencia: EvidenciaEquipo
    ) {

        val id = evidencia.id

        if (id == null) {

            Log.e(
                "API_EVIDENCIA",
                "No se puede eliminar una evidencia sin ID"
            )

            return
        }


        viewModelScope.launch {

            try {

                evidenciaRepository.eliminar(id)


                evidenciasServidor.removeAll {
                    it.id == id
                }


                Log.d(
                    "API_EVIDENCIA",
                    "Evidencia eliminada correctamente. ID: $id"
                )


            } catch (e: retrofit2.HttpException) {

                if (e.code() == 404) {

                    evidenciasServidor.removeAll {
                        it.id == id
                    }


                    Log.d(
                        "API_EVIDENCIA",
                        "Evidencia ya no existía en servidor. Eliminada de Android. ID: $id"
                    )

                } else {

                    Log.e(
                        "API_EVIDENCIA",
                        "Error HTTP eliminando evidencia: ${e.code()}"
                    )
                }


            } catch (e: Exception) {

                Log.e(
                    "API_EVIDENCIA",
                    "Error eliminando evidencia: ${e.message}"
                )
            }
        }
    }






}


