package com.duoc.aquachileapp.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.lifecycle.ViewModel
import com.duoc.aquachileapp.R
import com.duoc.aquachileapp.domain.Reglas
import com.duoc.aquachileapp.domain.ReglasEft
import com.duoc.aquachileapp.domain.DatosFaenaEft
import com.duoc.aquachileapp.domain.EstadoPuerto
import com.duoc.aquachileapp.model.CHECKLIST
import com.duoc.aquachileapp.model.Estado
import com.duoc.aquachileapp.model.EvidenciaEquipo
import com.duoc.aquachileapp.model.NivelSalud
import com.duoc.aquachileapp.model.PreChequeo
import com.duoc.aquachileapp.model.ResultadoValidacion
import com.duoc.aquachileapp.model.Usuario
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class NuevoViewModel : ViewModel() {

    var catalogoVerificado by mutableStateOf(false)
        private set

    fun actualizarDisponibilidadEft() {

        val principal = buzosRegistrados.firstOrNull {
            it.id.toString() == buzoPrincipalId
        }

        val emergencia = buzosRegistrados.firstOrNull {
            it.id.toString() == buzoEmergenciaId
        }

        buzoHabilitado =
            catalogoVerificado && principal?.habilitado == true

        historialVerificado =
            catalogoVerificado &&
            principal?.historialVerificado == true &&
            principal.disponibilidad == "DISPONIBLE"

        ultimaInmersion = runCatching {
            java.time.Instant.parse(
                principal?.ultimaInmersion.orEmpty()
            ).atZone(
                java.time.ZoneId.of("America/Santiago")
            ).format(formatoEft)
        }.getOrDefault("")

        emergenciaDisponible =
            catalogoVerificado &&
            emergencia?.habilitado == true &&
            emergencia.disponibilidad == "DISPONIBLE" &&
            emergencia.id.toString() != buzoPrincipalId
    }


    val buzosRegistrados = mutableStateListOf<
        com.duoc.aquachileapp.data.Remote.BuzoResumenDto>()

    var cargandoBuzos by mutableStateOf(false)
        private set

    var errorBuzos by mutableStateOf<String?>(null)
        private set

    suspend fun cargarBuzos(context: android.content.Context) {
        catalogoVerificado = false
        buzosRegistrados.clear()
        actualizarDisponibilidadEft()
        cargandoBuzos = true
        errorBuzos = null

        val sesion = com.duoc.aquachileapp.data.Remote
            .SesionSegura.capturarSesion()

        try {
            val usuarioId = sesion?.second?.id

            if (sesion == null || usuarioId == null) {
                errorBuzos = "Inicia sesion nuevamente"
                return
            }

            val preferencias = context.getSharedPreferences(
                "catalogo_buzos_eft",
                android.content.Context.MODE_PRIVATE
            )

            val clave = "buzos_$usuarioId"
            val gson = com.google.gson.Gson()

            val tipo = object : com.google.gson.reflect.TypeToken<
                List<com.duoc.aquachileapp.data.Remote.BuzoResumenDto>
            >() {}.type

            val cache = runCatching {
                gson.fromJson<
                    List<com.duoc.aquachileapp.data.Remote.BuzoResumenDto>
                >(preferencias.getString(clave, "[]"), tipo)
            }.getOrNull().orEmpty()

            buzosRegistrados.addAll(cache)

            try {
                val api = com.duoc.aquachileapp.data.Remote
                    .RetrofitClient.apiConToken(sesion.first)

                val lista = api.listarBuzos()

                if (com.duoc.aquachileapp.data.Remote
                        .SesionSegura.token != sesion.first) return

                buzosRegistrados.clear()
                buzosRegistrados.addAll(lista)
                catalogoVerificado = true
                actualizarDisponibilidadEft()

                preferencias.edit()
                    .putString(clave, gson.toJson(lista))
                    .apply()

            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {

                if (com.duoc.aquachileapp.data.Remote
                        .SesionSegura.token != sesion.first) return

                errorBuzos = if (cache.isNotEmpty()) {
                    "Catalogo local: disponibilidad sin verificar"
                } else {
                    "Conectate para descargar el catalogo de buzos"
                }
            }

        } finally {
            cargandoBuzos = false
        }
    }



    fun seleccionarPrincipal(
        seleccionado: com.duoc.aquachileapp.data.Remote.BuzoResumenDto
    ) {
        if (buzoPrincipalId != seleccionado.id.toString()) {
            buzoPrincipalId = seleccionado.id.toString()
            buzo = seleccionado.nombre
            buzoHabilitado = seleccionado.habilitado
            buzoEmergenciaId = ""
            emergenciaDisponible = false
            historialVerificado = false
            ultimaInmersion = ""
            astVigente = false
            examenPreocupacionalVigente = false
            testEsfuerzoVigente = false
            puntajeEscuelaCalbuco = ""
            actualizarDisponibilidadEft()
        }
    }

    fun seleccionarEmergencia(
        seleccionado: com.duoc.aquachileapp.data.Remote.BuzoResumenDto
    ) {
        if (seleccionado.id.toString() != buzoPrincipalId) {
            buzoEmergenciaId = seleccionado.id.toString()
            actualizarDisponibilidadEft()
        }
    }


    var profundidadMetros by mutableStateOf("")
    var buzoPrincipalId by mutableStateOf("")
    var buzoEmergenciaId by mutableStateOf("")
    var buzoHabilitado by mutableStateOf(false)
    var emergenciaDisponible by mutableStateOf(false)
    var astVigente by mutableStateOf(false)
    var estadoPuerto by mutableStateOf(EstadoPuerto.DESCONOCIDO)
    var ultimaInmersion by mutableStateOf("")
    var historialVerificado by mutableStateOf(false)

    private val formatoEft =
        DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm")
            .withResolverStyle(
                java.time.format.ResolverStyle.STRICT
            )

    val datosFaenaEft: DatosFaenaEft
        get() = DatosFaenaEft(
            profundidadMetros = profundidadMetros.toIntOrNull(),
            buzoPrincipalId = buzoPrincipalId.toLongOrNull()
                ?.takeIf { it > 0 },
            buzoEmergenciaId = buzoEmergenciaId.toLongOrNull()
                ?.takeIf { it > 0 },
            buzoHabilitado = buzoHabilitado,
            emergenciaDisponible = emergenciaDisponible,
            astVigente = astVigente,
            documentoMedicoVigente = examenPreocupacionalVigente,
            puntajeEscuela = puntajeEscuelaCalbuco.toIntOrNull(),
            estadoPuerto = estadoPuerto,
            tieneFotoEquipamiento = evidenciasEquipos.any {
                !it.uriFotoActual.isNullOrBlank()
            },
            ultimaInmersion = runCatching {
                LocalDateTime.parse(ultimaInmersion, formatoEft)
            }.getOrNull(),
            historialVerificado = historialVerificado &&
                (ultimaInmersion.isBlank() || runCatching {
                    LocalDateTime.parse(ultimaInmersion, formatoEft)
                }.isSuccess)
        )

    val evaluacionEft
        get() = ReglasEft.evaluar(datosFaenaEft)

    val bloqueadoEft: Boolean
        get() = evaluacionEft.bloqueado || validacion.estaBloqueado


    var centro by mutableStateOf("")
    var buzo by mutableStateOf("")
    var supervisor by mutableStateOf("")

    val items = CHECKLIST.toMutableStateList()

    var observaciones by mutableStateOf("")

    val fotos = mutableStateListOf<String>()

    var idEnEdicion by mutableStateOf<Int?>(null)
        private set

    private var fechaEnEdicion: String? = null

    val evidenciasEquipos = mutableStateListOf(
        EvidenciaEquipo("maleta_aire", "Maleta de Suministro de Aire", resFotoReferencia = R.drawable.maleta_suministro_1),
        EvidenciaEquipo("filtros_compresor", "Filtros del Compresor", resFotoReferencia = R.drawable.filtros_compresor),
        EvidenciaEquipo("aletas_buceo", "Aletas de Buceo", resFotoReferencia = R.drawable.aletas),
        EvidenciaEquipo("dispositivo_census", "Dispositivo Census", resFotoReferencia = R.drawable.dispositivo_census)
    )

    var sistolica by mutableStateOf("120")
    var diastolica by mutableStateOf("80")
    var saturacion by mutableStateOf("98")

    val alertas = mutableStateListOf<String>()

    var edad by mutableStateOf("45")
    var pesoKg by mutableStateOf("80.0")
    var alturaCm by mutableStateOf("172.0")

    var examenPreocupacionalVigente by mutableStateOf(true)
    var testEsfuerzoVigente by mutableStateOf(false)
    var puntajeEscuelaCalbuco by mutableStateOf("85")

    var error by mutableStateOf<String?>(null)

    val salud: NivelSalud?
        get() {
            val sis = sistolica.toIntOrNull() ?: return null
            val dia = diastolica.toIntOrNull() ?: return null
            val sat = saturacion.toIntOrNull() ?: return null
            return Reglas.nivelSalud(sis, dia, sat, alertas.size)
        }

    val validacion: ResultadoValidacion
        get() {
            val edadNum = edad.toIntOrNull() ?: 30
            val pesoNum = pesoKg.toDoubleOrNull() ?: 70.0
            val alturaNum = alturaCm.toDoubleOrNull() ?: 170.0
            val puntajeNum = puntajeEscuelaCalbuco.toIntOrNull() ?: 80
            val sisNum = sistolica.toIntOrNull() ?: 120
            val diaNum = diastolica.toIntOrNull() ?: 80
            val satNum = saturacion.toIntOrNull() ?: 98

            return Reglas.evaluarValidacion(
                edad = edadNum,
                pesoKg = pesoNum,
                alturaCm = alturaNum,
                examenPreocupacionalVigente = examenPreocupacionalVigente,
                testEsfuerzoVigente = testEsfuerzoVigente,
                puntajeEscuelaCalbuco = puntajeNum,
                sistolica = sisNum,
                diastolica = diaNum,
                saturacion = satNum,
                alertasSalud = alertas.toList(),
                itemsChecklist = items.toList()
            )
        }

    fun prepararDatos(usuario: Usuario?) {
        if (centro.isBlank()) centro = "Centro Puerto Montt"
        if (usuario == null) return

        if (!usuario.esSupervisor) {
            buzoPrincipalId = usuario.id?.toString().orEmpty()
        }

        edad = usuario.edad.toString()
        pesoKg = usuario.pesoKg.toString()
        alturaCm = usuario.alturaCm.toString()
        examenPreocupacionalVigente = usuario.examenPreocupacionalVigente
        testEsfuerzoVigente = usuario.testEsfuerzoVigente
        puntajeEscuelaCalbuco = usuario.puntajeEscuelaCalbuco.toString()

        if (usuario.esSupervisor) {
            if (supervisor.isBlank()) supervisor = usuario.nombre
        } else {
            if (buzo.isBlank()) buzo = usuario.nombre
        }
    }

    fun cambiarEstado(indice: Int, estado: Estado) {
        items[indice] = items[indice].copy(estado = estado)
        error = null
    }

    fun cambiarObservacion(indice: Int, observacion: String) {
        items[indice] = items[indice].copy(observacion = observacion)
        error = null
    }

    fun adjuntarFotoEquipo(idEquipo: String, uriString: String) {
        val index = evidenciasEquipos.indexOfFirst { it.idEquipo == idEquipo }
        if (index >= 0) {
            val fechaAhora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm"))
            val idFaenaAct = if (centro.isNotBlank()) centro else "Faena Pre-Zarpe"
            val resp = if (buzo.isNotBlank()) buzo else if (supervisor.isNotBlank()) supervisor else "Responsable A cargo"

            evidenciasEquipos[index] = evidenciasEquipos[index].copy(
                uriFotoActual = uriString,
                fechaHora = fechaAhora,
                idFaena = idFaenaAct,
                responsable = resp
            )
            if (uriString !in fotos) {
                fotos.add(uriString)
            }
        }
    }

    fun eliminarFotoEquipo(idEquipo: String) {
        val index = evidenciasEquipos.indexOfFirst { it.idEquipo == idEquipo }
        if (index >= 0) {
            val uriAnterior = evidenciasEquipos[index].uriFotoActual
            evidenciasEquipos[index] = evidenciasEquipos[index].copy(
                uriFotoActual = null,
                fechaHora = null,
                idFaena = null,
                responsable = null
            )
            if (uriAnterior != null && evidenciasEquipos.none { it.uriFotoActual == uriAnterior }) {
                fotos.remove(uriAnterior)
            }
        }
    }

    fun agregarFotoItem(indice: Int, uri: String) {
        if (indice in items.indices) {
            val lista = items[indice].fotos.toMutableList()
            if (uri !in lista) {
                lista.add(uri)
                items[indice] = items[indice].copy(fotos = lista)
            }
        }
        if (uri !in fotos) {
            fotos.add(uri)
        }
    }

    fun eliminarFotoItem(indiceItem: Int, indiceFoto: Int) {
        if (indiceItem in items.indices) {
            val lista = items[indiceItem].fotos.toMutableList()
            if (indiceFoto in lista.indices) {
                val fotoEliminada = lista.removeAt(indiceFoto)
                items[indiceItem] = items[indiceItem].copy(fotos = lista)
                if (items.none { fotoEliminada in it.fotos }) {
                    fotos.remove(fotoEliminada)
                }
            }
        }
    }

    fun marcarAlerta(pregunta: String) {
        if (pregunta in alertas) {
            alertas.remove(pregunta)
        } else {
            alertas.add(pregunta)
        }
    }

    fun cargarParaEditar(
        preChequeo: PreChequeo
    ) {

        // Guardamos ID y fecha originales
        idEnEdicion = preChequeo.id
        fechaEnEdicion = preChequeo.fecha

        profundidadMetros = preChequeo.profundidadMetros?.toString().orEmpty()
        buzoPrincipalId = preChequeo.buzoPrincipalId?.toString().orEmpty()
        buzoEmergenciaId = preChequeo.buzoEmergenciaId?.toString().orEmpty()
        buzoHabilitado = false
        emergenciaDisponible = false
        astVigente = preChequeo.astVigente == true
        estadoPuerto = runCatching {
            EstadoPuerto.valueOf(preChequeo.estadoPuerto.orEmpty())
        }.getOrDefault(EstadoPuerto.DESCONOCIDO)
        ultimaInmersion = ""
        catalogoVerificado = false
        historialVerificado = false


        centro = preChequeo.centro
        buzo = preChequeo.buzo
        supervisor = preChequeo.supervisor

        observaciones = preChequeo.observaciones


        // Checklist
        items.clear()
        items.addAll(
            preChequeo.items
        )


        // Fotos
        fotos.clear()
        fotos.addAll(
            preChequeo.fotos
        )


        // Salud
        sistolica =
            preChequeo.sistolica.toString()

        diastolica =
            preChequeo.diastolica.toString()

        saturacion =
            preChequeo.saturacion.toString()


        // Alertas
        alertas.clear()
        alertas.addAll(
            preChequeo.alertas
        )


        // Perfil del buzo
        edad =
            preChequeo.edad.toString()

        pesoKg =
            preChequeo.pesoKg.toString()

        alturaCm =
            preChequeo.alturaCm.toString()


        examenPreocupacionalVigente =
            preChequeo.examenPreocupacionalVigente

        testEsfuerzoVigente =
            preChequeo.testEsfuerzoVigente


        puntajeEscuelaCalbuco =
            preChequeo.puntajeEscuelaCalbuco.toString()


        // Evidencias
        evidenciasEquipos.clear()

        evidenciasEquipos.addAll(
            preChequeo.evidenciasEquipos
        )


        error = null
    }

    fun crear(soloLocal: Boolean = false): PreChequeo? {

        actualizarDisponibilidadEft()
        val sis = sistolica.toIntOrNull()
        val dia = diastolica.toIntOrNull()
        val sat = saturacion.toIntOrNull()
        val hayObservacion = items.any {
            it.estado == Estado.NO_CUMPLE || it.estado == Estado.OBSERVADO
        }

        error = when {
            edad.toIntOrNull()?.let { it >= 18 } != true ||
                pesoKg.toDoubleOrNull()?.let { it.isFinite() && it >= 30 } != true ||
                alturaCm.toDoubleOrNull()?.let { it.isFinite() && it >= 100 } != true ->
                "Completa correctamente los datos del perfil"

            evaluacionEft.bloqueado && !soloLocal ->
                evaluacionEft.bloqueos.joinToString(" | ")

            centro.isBlank() || buzo.isBlank() || supervisor.isBlank() ->
                "Completa el centro, el buzo y el supervisor"
            items.any { it.estado == Estado.PENDIENTE } ->
                "Evalúa todos los ítems del checklist"
            hayObservacion && observaciones.isBlank() ->
                "Escribe una observación que justifique"
            sis == null || dia == null || sat == null ->
                "Completa presión y saturación"
            sat !in 50..100 || sis !in 70..250 || dia !in 40..150 ->
                "Valores de salud fuera de rango"
            validacion.estaBloqueado && !soloLocal ->
                "Aprobación bloqueada por requisitos de perfil o equipos: ${validacion.motivosBloqueo.firstOrNull()}"
            else -> null
        }

        if (error != null || sis == null || dia == null || sat == null) {
            return null
        }

        val fecha =
            fechaEnEdicion
                ?: LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern(
                        "dd-MM-yyyy HH:mm"
                    )
                )
        val edadNum = edad.toIntOrNull() ?: 45
        val pesoNum = pesoKg.toDoubleOrNull() ?: 80.0
        val alturaNum = alturaCm.toDoubleOrNull() ?: 172.0
        val puntajeNum = puntajeEscuelaCalbuco.toIntOrNull() ?: 85

        return PreChequeo(
            id = idEnEdicion?:0,
            centro = centro.trim(),
            fecha = fecha,
            buzo = buzo.trim(),
            supervisor = supervisor.trim(),
            items = items.toList(),
            observaciones = observaciones.trim(),
            fotos = fotos.toList(),
            sistolica = sis,
            diastolica = dia,
            saturacion = sat,
            alertas = alertas.toList(),
            edad = edadNum,
            pesoKg = pesoNum,
            alturaCm = alturaNum,
            examenPreocupacionalVigente = examenPreocupacionalVigente,
            testEsfuerzoVigente = testEsfuerzoVigente,
            puntajeEscuelaCalbuco = puntajeNum,
            evidenciasEquipos = evidenciasEquipos.toList(),
            profundidadMetros = profundidadMetros.toIntOrNull(),
            buzoPrincipalId = buzoPrincipalId.toLongOrNull(),
            buzoEmergenciaId = buzoEmergenciaId.toLongOrNull(),
            buzoHabilitado = buzoHabilitado,
            emergenciaDisponible = emergenciaDisponible,
            astVigente = astVigente,
            estadoPuerto = estadoPuerto.name,
            ultimaInmersion = ultimaInmersion,
            historialVerificado = historialVerificado,
            resultadoEft = when {
                (soloLocal || bloqueadoEft) -> "BLOQUEADO"
                evaluacionEft.advertencias.isNotEmpty() ||
                    validacion.advertencias.isNotEmpty() ||
                    hayObservacion -> "OBSERVADO"
                else -> "APROBADO PARA REVISION"
            }
        )
    }

    fun limpiar() {

        catalogoVerificado = false
        buzosRegistrados.clear()

        profundidadMetros = ""
        buzoPrincipalId = ""
        buzoEmergenciaId = ""
        buzoHabilitado = false
        emergenciaDisponible = false
        astVigente = false
        estadoPuerto = EstadoPuerto.DESCONOCIDO
        ultimaInmersion = ""
        historialVerificado = false

        idEnEdicion = null
        fechaEnEdicion = null

        centro = "Centro Puerto Montt"
        buzo = ""
        supervisor = ""
        items.clear()
        items.addAll(CHECKLIST)
        observaciones = ""
        fotos.clear()
        evidenciasEquipos.clear()
        evidenciasEquipos.addAll(
            listOf(
                EvidenciaEquipo("maleta_aire", "Maleta de Suministro de Aire", resFotoReferencia = R.drawable.maleta_suministro),
                EvidenciaEquipo("filtros_compresor", "Filtros del Compresor", resFotoReferencia = R.drawable.filtros_compresor),
                EvidenciaEquipo("aletas_buceo", "Aletas de Buceo", resFotoReferencia = R.drawable.aletas),
                EvidenciaEquipo("dispositivo_census", "Dispositivo Census", resFotoReferencia = R.drawable.dispositivo_census)
            )
        )
        sistolica = "120"
        diastolica = "80"
        saturacion = "98"
        alertas.clear()
        edad = "45"
        pesoKg = "80.0"
        alturaCm = "172.0"
        examenPreocupacionalVigente = true
        testEsfuerzoVigente = false
        puntajeEscuelaCalbuco = "85"
        error = null


    }
}
