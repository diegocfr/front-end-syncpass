package cl.duoc.syncpass.ui.viewmodels

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.SyncPassApplication
import cl.duoc.syncpass.data.ResultadoSync
import cl.duoc.syncpass.data.Sesion
import cl.duoc.syncpass.data.local.*
import cl.duoc.syncpass.data.model.EstadoValidacion
import cl.duoc.syncpass.data.model.Rol
import cl.duoc.syncpass.data.model.TipoParticipante
import cl.duoc.syncpass.data.ActividadRequest
import cl.duoc.syncpass.data.ProyectoRequest
import cl.duoc.syncpass.data.UsuarioDto
import cl.duoc.syncpass.util.ContenidoQr
import cl.duoc.syncpass.util.Formatos
import cl.duoc.syncpass.util.Geo
import cl.duoc.syncpass.util.QrPayload
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class SyncPassViewModel(app: Application) : AndroidViewModel(app) {
    private val contenedor = (app as SyncPassApplication).container
    private val repo = contenedor.repositorio
    private val ubicacion = contenedor.ubicacion

    val sesion: StateFlow<Sesion?> = repo.sesionActual
    val sincronizando: StateFlow<Boolean> = repo.sincronizando
    val ultimaSync: StateFlow<Long> = repo.ultimaSync

    val enLinea: StateFlow<Boolean> = contenedor.conectividad.estado
        .stateIn(viewModelScope, SharingStarted.Eagerly, contenedor.conectividad.hayConexion())

    val cola: StateFlow<ResumenCola> = repo.resumenCola()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ResumenCola())

    fun actividadesPara(s: Sesion): Flow<List<ActividadEntity>> =
        if (s.rol == Rol.ALUMNO) repo.actividadesAsignadas(s.usuarioId) else repo.actividades()

    val proyectos: StateFlow<List<ProyectoEntity>> = repo.proyectos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var isLoading by mutableStateOf(false)
    var mensaje by mutableStateOf<String?>(null)
    var alumnos by mutableStateOf<List<UsuarioDto>>(emptyList())

    init {
        viewModelScope.launch {
            var habiaConexion = enLinea.value
            enLinea.collect { hayConexion ->
                if (!habiaConexion && hayConexion && sesion.value != null && cola.value.total > 0) {
                    avisar("Conexión recuperada. Enviando registros pendientes…")
                    sincronizar(silencioso = true)
                }
                habiaConexion = hayConexion
            }
        }
    }

    fun actividad(id: Long) = repo.actividad(id)
    fun asignaciones(id: Long) = repo.asignaciones(id)
    fun inscritos(id: Long) = repo.inscritos(id)
    fun asistencias(id: Long) = repo.asistencias(id)
    fun encuestas(id: Long) = repo.encuestas(id)
    fun misInscripciones(codigo: String) = repo.inscripcionesDe(codigo)
    fun miEncuesta(actividadId: Long, codigo: String) = repo.encuestaDe(actividadId, codigo)
    suspend fun proyecto(id: Long) = repo.proyecto(id)

    fun sincronizarAhora() = viewModelScope.launch { sincronizar(silencioso = false) }

    private suspend fun sincronizar(silencioso: Boolean) {
        when (val r = repo.sincronizar()) {
            is ResultadoSync.Ok -> if (!silencioso || r.enviados > 0 || r.rechazados > 0) {
                var texto = "Sincronizado"
                if (r.enviados > 0) texto += " · ${r.enviados} enviados"
                if (r.rechazados > 0) texto += " · ${r.rechazados} rechazados"
                avisar(texto)
            }
            is ResultadoSync.Error -> if (!silencioso) {
                avisar(if (r.sinConexion) "Sin conexión: los registros quedan guardados y se enviarán solos." else r.mensaje)
            }
            ResultadoSync.SinSesion -> Unit
        }
    }

    fun guardarProyecto(
        id: Long?, titulo: String, descripcion: String, area: String, unidadVecinal: String,
        inicio: String, termino: String, estado: String, alTerminar: () -> Unit
    ) = trabajar {
        val inicioIso = if (inicio.isBlank()) null else Formatos.aIso(inicio)
        val terminoIso = if (termino.isBlank()) null else Formatos.aIso(termino)
        when {
            titulo.isBlank() || area.isBlank() || unidadVecinal.isBlank() -> avisar("Completa título, área y unidad vecinal.")
            inicio.isNotBlank() && inicioIso == null -> avisar("La fecha de inicio debe ser dd/mm/aaaa.")
            termino.isNotBlank() && terminoIso == null -> avisar("La fecha de término debe ser dd/mm/aaaa.")
            inicioIso != null && terminoIso != null && terminoIso < inicioIso -> avisar("El término no puede ser antes del inicio.")
            else -> repo.guardarProyecto(id, ProyectoRequest(titulo.trim(), descripcion.trim(), area.trim(), unidadVecinal.trim(), inicioIso, terminoIso, estado))
                .onSuccess { avisar("Proyecto guardado."); alTerminar() }
                .onFailure { avisar(it.message) }
        }
    }

    fun eliminarProyecto(id: Long, alTerminar: () -> Unit) = trabajar {
        repo.eliminarProyecto(id)
            .onSuccess { avisar("Proyecto eliminado."); alTerminar() }
            .onFailure { avisar(it.message) }
    }

    fun guardarActividad(
        id: Long?, proyectoId: Long?, nombre: String, descripcion: String, fechaHora: String, cupos: String,
        lugar: String, latitud: String, longitud: String, radio: String, estado: String, alTerminar: () -> Unit
    ) = trabajar {
        val epoch = Formatos.deEntradaFechaHora(fechaHora)
        val nCupos = cupos.trim().toIntOrNull()
        val lat = latitud.trim().replace(',', '.').toDoubleOrNull()
        val lon = longitud.trim().replace(',', '.').toDoubleOrNull()
        val nRadio = radio.trim().toIntOrNull()
        when {
            proyectoId == null -> avisar("Selecciona el proyecto.")
            nombre.isBlank() || lugar.isBlank() -> avisar("Completa el nombre y el lugar.")
            epoch == null -> avisar("La fecha y hora deben ser dd/mm/aaaa hh:mm.")
            nCupos == null || nCupos !in 1..1000 -> avisar("Los cupos deben ser un número entre 1 y 1000.")
            lat == null || lat !in -90.0..90.0 || lon == null || lon !in -180.0..180.0 -> avisar("Revisa las coordenadas.")
            nRadio == null || nRadio !in 20..5000 -> avisar("El radio debe estar entre 20 y 5000 metros.")
            else -> repo.guardarActividad(
                id, ActividadRequest(proyectoId, nombre.trim(), descripcion.trim(), epoch, nCupos, lugar.trim(), lat, lon, nRadio, estado)
            ).onSuccess { avisar("Actividad guardada."); alTerminar() }
                .onFailure { avisar(it.message) }
        }
    }

    fun eliminarActividad(id: Long, alTerminar: () -> Unit) = trabajar {
        repo.eliminarActividad(id)
            .onSuccess { avisar("Actividad eliminada."); alTerminar() }
            .onFailure { avisar(it.message) }
    }

    fun cargarAlumnos() = trabajar {
        repo.listarAlumnos()
            .onSuccess { alumnos = it }
            .onFailure { avisar(it.message) }
    }

    fun cambiarAsignacion(actividadId: Long, alumno: UsuarioDto, asignar: Boolean) = trabajar {
        val r = if (asignar) repo.asignarVoluntario(actividadId, alumno) else repo.quitarVoluntario(actividadId, alumno.id)
        r.onSuccess { avisar(if (asignar) "${alumno.nombre} asignado/a." else "${alumno.nombre} quitado/a.") }
            .onFailure { avisar(it.message) }
    }

    fun usarMiUbicacion(alObtener: (Double, Double) -> Unit) = trabajar {
        val u = ubicacion.ubicacionActual()
        if (u == null) avisar("No se pudo obtener la ubicación. Revisa el permiso y el GPS.")
        else {
            alObtener(u.latitude, u.longitude)
            avisar("Ubicación cargada (precisión ±${u.accuracy.toInt()} m).")
        }
    }

    fun procesarPaseEscaneado(actividad: ActividadEntity, texto: String?) {
        when (val qr = QrPayload.leer(texto)) {
            is ContenidoQr.Pase -> {
                if (qr.actividadId != actividad.id) avisar("Este pase es de otra actividad (#${qr.actividadId}).")
                else marcarAsistencia(actividad, qr.codigoParticipante, qr.tipoParticipante, "QR")
            }
            is ContenidoQr.Actividad -> avisar("Ese es el QR de la actividad. Escanea el pase personal del asistente.")
            ContenidoQr.Invalido -> if (texto != null) avisar("El código QR no es un pase de SyncPass.")
        }
    }

    fun marcarAsistenciaManual(actividad: ActividadEntity, codigo: String, tipo: String) {
        val limpio = codigo.trim().uppercase(Locale.ROOT)
        if (!Regex("^[A-Z0-9-]{3,20}$").matches(limpio)) {
            avisar("El código debe tener entre 3 y 20 letras, números o guiones (ej: P-0004).")
            return
        }
        marcarAsistencia(actividad, limpio, tipo, "MANUAL")
    }

    private fun marcarAsistencia(actividad: ActividadEntity, codigo: String, tipo: String, metodo: String) = viewModelScope.launch {
        val s = sesion.value ?: return@launch
        repo.asistenciaDe(actividad.id, codigo)?.let {
            avisar("$codigo ya tenía asistencia (${Formatos.hora(it.marcadoEn)}).")
            return@launch
        }
        val gps = ubicacion.ubicacionActual()
        val v = Geo.validar(gps?.latitude, gps?.longitude, actividad.latitud, actividad.longitud, actividad.radioMetros)
        val ahora = System.currentTimeMillis()
        repo.guardarAsistencia(
            AsistenciaEntity(
                uuid = UUID.randomUUID().toString(),
                actividadId = actividad.id,
                codigoParticipante = codigo,
                tipoParticipante = if (tipo in TipoParticipante.todos) tipo else "VECINO",
                metodo = metodo,
                marcadoEn = ahora,
                latitud = gps?.latitude,
                longitud = gps?.longitude,
                distanciaMetros = v.distanciaMetros,
                estadoValidacion = v.estado,
                registradoPorId = s.usuarioId,
                registradoPorNombre = s.nombre,
                updatedAt = ahora,
                isSynced = false
            )
        )
        val inscrito = repo.inscripcionDe(actividad.id, codigo)?.estado == "INSCRITO"
        val detalle = when (v.estado) {
            EstadoValidacion.VALIDA -> "a ${v.distanciaMetros?.toInt()} m del recinto"
            EstadoValidacion.FUERA_DE_RADIO -> "⚠ FUERA del radio (${v.distanciaMetros?.toInt()} m)"
            else -> "sin GPS"
        }
        val extra = if (inscrito) "" else " · sin inscripción previa"
        val red = if (enLinea.value) "" else " · se enviará al recuperar señal"
        avisar("✓ Asistencia de $codigo registrada ($detalle)$extra$red")
    }

    fun inscribirse(actividad: ActividadEntity, tipo: String) = trabajar {
        val s = sesion.value ?: return@trabajar
        val existente = repo.inscripcionDe(actividad.id, s.codigoParticipante)
        if (existente?.estado == "INSCRITO") {
            avisar("Ya estás inscrito/a.")
            return@trabajar
        }
        if (repo.contarInscritos(actividad.id) >= actividad.cupos) {
            avisar("No quedan cupos en esta actividad.")
            return@trabajar
        }
        val ahora = System.currentTimeMillis()
        repo.guardarInscripcion(
            InscripcionEntity(
                uuid = existente?.uuid ?: UUID.randomUUID().toString(),
                actividadId = actividad.id,
                codigoParticipante = s.codigoParticipante,
                nombreParticipante = s.nombre,
                tipoParticipante = tipo,
                estado = "INSCRITO",
                creadoEn = existente?.creadoEn ?: ahora,
                updatedAt = ahora,
                isSynced = false
            )
        )
        avisar("¡Listo! Ya tienes tu pase QR para “${actividad.nombre}”.")
    }

    fun procesarQrActividad(texto: String?, abrirEncuesta: (Long) -> Unit) = viewModelScope.launch {
        when (val qr = QrPayload.leer(texto)) {
            is ContenidoQr.Actividad -> {
                if (repo.actividadPorId(qr.actividadId) == null) avisar("Actividad no encontrada. Sincroniza e inténtalo de nuevo.")
                else abrirEncuesta(qr.actividadId)
            }
            is ContenidoQr.Pase -> avisar("Ese es un pase personal. Escanea el QR que muestra el voluntario o docente.")
            ContenidoQr.Invalido -> if (texto != null) avisar("El código QR no es de SyncPass.")
        }
    }

    fun enviarEncuesta(
        actividadId: Long, satisfaccion: Int, utilidad: Int, comentario: String, alTerminar: () -> Unit
    ) = trabajar {
        val s = sesion.value ?: return@trabajar
        when {
            satisfaccion !in 1..5 -> avisar("Elige de 1 a 5 estrellas.")
            utilidad !in 1..5 -> avisar("Indica qué tan útil fue el taller.")
            else -> {
                val ahora = System.currentTimeMillis()
                val previa = repo.encuestaExistente(actividadId, s.codigoParticipante)
                repo.guardarEncuesta(
                    EncuestaEntity(
                        uuid = previa?.uuid ?: UUID.randomUUID().toString(),
                        actividadId = actividadId,
                        codigoParticipante = s.codigoParticipante,
                        satisfaccion = satisfaccion,
                        utilidad = utilidad,
                        comentario = comentario.trim().take(300).ifBlank { null },
                        enviadoEn = ahora,
                        updatedAt = ahora,
                        isSynced = false
                    )
                )
                avisar(if (previa == null) "¡Gracias por tu opinión!" else "Respuesta actualizada.")
                alTerminar()
            }
        }
    }

    private fun avisar(texto: String?) {
        if (!texto.isNullOrBlank()) mensaje = texto
    }

    fun limpiarMensaje() {
        mensaje = null
    }

    private fun trabajar(bloque: suspend () -> Unit) = viewModelScope.launch {
        if (isLoading) return@launch
        isLoading = true
        try {
            bloque()
        } finally {
            isLoading = false
        }
    }
}
