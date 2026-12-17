package cl.duoc.syncpass.data

import cl.duoc.syncpass.data.local.*
import cl.duoc.syncpass.network.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

sealed interface ResultadoSync {
    data class Ok(val enviados: Int, val rechazados: Int, val descargados: Int) : ResultadoSync
    data class Error(val mensaje: String, val sinConexion: Boolean) : ResultadoSync
    data object SinSesion : ResultadoSync
}

class SyncPassRepository(
    private val db: SyncPassDatabase,
    private val sesion: SessionManager,
    private val alCambiarDatosLocales: () -> Unit
) {
    private val catalogo = db.catalogoDao()
    private val tx = db.transaccionDao()

    private val authApi = RetrofitClient.autenticacionService
    private val actividadesApi = RetrofitClient.actividadesService
    private val syncApi = RetrofitClient.sincronizacionService

    private fun bearer(): String {
        val token = sesion.token ?: throw ErrorServidor(401, "Debes iniciar sesión.")
        return if (token.startsWith("Bearer ")) token else "Bearer $token"
    }

    private fun <T> retrofit2.Response<T>.datos(): T {
        if (code() == 401) sesion.expirar()
        return cuerpo()
    }

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    val sesionActual: StateFlow<Sesion?> = sesion.sesion
    val ultimaSync: StateFlow<Long> = sesion.ultimaSync

    suspend fun login(email: String, clave: String): Result<Sesion> = llamar {
        val r = authApi.login(LoginRequest(email.trim().lowercase(), clave)).cuerpo()
        iniciarSesion(r)
    }

    suspend fun registrar(nombre: String, email: String, clave: String, rol: String, codigoDocente: String?): Result<Sesion> =
        llamar {
            val r = authApi.registrar(RegisterRequest(nombre.trim(), email.trim().lowercase(), clave, rol, codigoDocente)).cuerpo()
            iniciarSesion(r)
        }

    private suspend fun iniciarSesion(r: AuthResponse): Sesion {
        val anterior = sesion.sesion.value?.usuarioId
        if (anterior != null && anterior != r.usuario.id) limpiarDatosLocales()
        sesion.guardar(r)
        return sesion.sesion.value!!
    }

    suspend fun cerrarSesion() {
        limpiarDatosLocales()
        sesion.cerrar()
    }

    private suspend fun limpiarDatosLocales() = withContext(Dispatchers.IO) {
        db.clearAllTables()
        sesion.cursorCatalogo = 0
        sesion.cursorTransacciones = 0
    }

    suspend fun listarAlumnos(): Result<List<UsuarioDto>> = llamar { authApi.getUsuarios(bearer(), "ALUMNO").datos() }

    fun proyectos() = catalogo.observarProyectos()
    fun actividades() = catalogo.observarActividades()
    fun actividadesAsignadas(voluntarioId: Long) = catalogo.observarActividadesAsignadas(voluntarioId)
    fun actividad(id: Long) = catalogo.observarActividad(id)
    fun asignaciones(actividadId: Long) = catalogo.observarAsignaciones(actividadId)
    suspend fun proyecto(id: Long) = catalogo.proyecto(id)
    suspend fun actividadPorId(id: Long) = catalogo.actividad(id)

    fun inscritos(actividadId: Long) = tx.observarInscritos(actividadId)
    fun inscripcionesDe(codigo: String) = tx.observarInscripcionesDe(codigo)
    fun asistencias(actividadId: Long) = tx.observarAsistencias(actividadId)
    fun encuestas(actividadId: Long) = tx.observarEncuestas(actividadId)
    fun encuestaDe(actividadId: Long, codigo: String) = tx.observarEncuesta(actividadId, codigo)
    fun resumenCola(): Flow<ResumenCola> = tx.observarResumenCola()

    suspend fun asistenciaDe(actividadId: Long, codigo: String) = tx.asistenciaPorClave(actividadId, codigo)
    suspend fun inscripcionDe(actividadId: Long, codigo: String) = tx.inscripcionPorClave(actividadId, codigo)
    suspend fun contarInscritos(actividadId: Long) = tx.contarInscritos(actividadId)

    suspend fun guardarAsistencia(a: AsistenciaEntity) = encolar { tx.upsertAsistencia(a) }
    suspend fun guardarInscripcion(i: InscripcionEntity) = encolar { tx.upsertInscripcion(i) }
    suspend fun guardarEncuesta(e: EncuestaEntity) = encolar { tx.upsertEncuesta(e) }
    suspend fun encuestaExistente(actividadId: Long, codigo: String) = tx.encuestaPorClave(actividadId, codigo)

    private suspend fun encolar(bloque: suspend () -> Unit) {
        withContext(Dispatchers.IO) { bloque() }
        alCambiarDatosLocales()
    }

    suspend fun guardarProyecto(id: Long?, req: ProyectoRequest): Result<ProyectoDto> = llamar {
        val dto = if (id == null) actividadesApi.crearProyecto(bearer(), req).datos()
        else actividadesApi.editarProyecto(bearer(), id, req).datos()
        catalogo.upsertProyectos(listOf(dto.aEntidad()))
        dto
    }

    suspend fun eliminarProyecto(id: Long): Result<Unit> = llamar {
        actividadesApi.eliminarProyecto(bearer(), id).exigirExito()
        catalogo.eliminarActividadesDeProyecto(id)
        catalogo.eliminarProyecto(id)
    }

    suspend fun guardarActividad(id: Long?, req: ActividadRequest): Result<ActividadDto> = llamar {
        val dto = if (id == null) actividadesApi.crearActividad(bearer(), req).datos()
        else actividadesApi.editarActividad(bearer(), id, req).datos()
        catalogo.upsertActividades(listOf(dto.aEntidad()))
        dto
    }

    suspend fun eliminarActividad(id: Long): Result<Unit> = llamar {
        actividadesApi.eliminarActividad(bearer(), id).exigirExito()
        catalogo.eliminarActividad(id)
    }

    suspend fun asignarVoluntario(actividadId: Long, alumno: UsuarioDto): Result<Unit> = llamar {
        val dto = actividadesApi.asignarVoluntario(bearer(), actividadId, AsignacionRequest(alumno.id, alumno.nombre)).datos()
        catalogo.upsertAsignaciones(listOf(dto.aEntidad()))
    }

    suspend fun quitarVoluntario(actividadId: Long, voluntarioId: Long): Result<Unit> = llamar {
        actividadesApi.quitarVoluntario(bearer(), actividadId, voluntarioId).exigirExito()
        catalogo.eliminarAsignacion(actividadId, voluntarioId)
    }

    suspend fun sincronizar(): ResultadoSync {
        if (sesion.sesion.value == null) return ResultadoSync.SinSesion
        if (_sincronizando.value) return ResultadoSync.Error("Ya se está sincronizando", false)
        _sincronizando.value = true
        try {
            val (enviados, rechazados) = subirPendientes()
            val descargados = descargarCatalogo() + descargarRegistros()
            sesion.registrarSyncExitosa(System.currentTimeMillis())
            return ResultadoSync.Ok(enviados, rechazados, descargados)
        } catch (e: Exception) {
            return ResultadoSync.Error(e.mensajeAmigable(), e.esFaltaDeConexion())
        } finally {
            _sincronizando.value = false
        }
    }

    private suspend fun subirPendientes(): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val inscripciones = tx.inscripcionesPendientes(LOTE)
        val asistencias = tx.asistenciasPendientes(LOTE)
        val encuestas = tx.encuestasPendientes(LOTE)
        if (inscripciones.isEmpty() && asistencias.isEmpty() && encuestas.isEmpty()) {
            return@withContext Pair(0, 0)
        }

        val request = PushRequest(
            inscripciones.map { it.aDto() },
            asistencias.map { it.aDto() },
            encuestas.map { it.aDto() }
        )
        val respuesta = syncApi.push(bearer(), request).datos()

        var enviados = 0
        var rechazados = 0
        for (r in respuesta.resultados) {
            if (r.resultado == "RECHAZADO") {
                rechazados++
                val mensaje = r.mensaje ?: "Rechazado por el servidor"
                when (r.tipo) {
                    "INSCRIPCION" -> tx.marcarErrorInscripcion(r.uuid, mensaje)
                    "ASISTENCIA" -> tx.marcarErrorAsistencia(r.uuid, mensaje)
                    else -> tx.marcarErrorEncuesta(r.uuid, mensaje)
                }
            } else {
                enviados++
                when (r.tipo) {
                    "INSCRIPCION" -> tx.marcarInscripcionesSincronizadas(listOf(r.uuid))
                    "ASISTENCIA" -> tx.marcarAsistenciasSincronizadas(listOf(r.uuid))
                    else -> tx.marcarEncuestasSincronizadas(listOf(r.uuid))
                }
            }
        }
        Pair(enviados, rechazados)
    }

    private suspend fun descargarCatalogo(): Int = withContext(Dispatchers.IO) {
        val r = actividadesApi.getCatalogo(bearer(), sesion.cursorCatalogo).datos()
        for (p in r.proyectos) {
            if (p.eliminado) catalogo.eliminarProyecto(p.id) else catalogo.upsertProyectos(listOf(p.aEntidad()))
        }
        for (a in r.actividades) {
            if (a.eliminado) catalogo.eliminarActividad(a.id) else catalogo.upsertActividades(listOf(a.aEntidad()))
        }
        for (a in r.asignaciones) {
            if (a.eliminado) catalogo.eliminarAsignacion(a.id) else catalogo.upsertAsignaciones(listOf(a.aEntidad()))
        }
        sesion.cursorCatalogo = r.serverTime
        r.proyectos.size + r.actividades.size + r.asignaciones.size
    }

    private suspend fun descargarRegistros(): Int = withContext(Dispatchers.IO) {
        val r = syncApi.pull(bearer(), sesion.cursorTransacciones).datos()
        for (d in r.inscripciones) {
            val local = tx.inscripcionPorClave(d.actividadId, d.codigoParticipante)
            if (local == null || debeAplicarRemoto(local.isSynced, local.updatedAt, d.updatedAt)) {
                if (local != null && local.uuid != d.uuid) tx.eliminarInscripcion(local.uuid)
                tx.upsertInscripcion(d.aEntidad())
            }
        }
        for (d in r.asistencias) {
            val local = tx.asistenciaPorClave(d.actividadId, d.codigoParticipante)
            if (local == null || debeAplicarRemoto(local.isSynced, local.updatedAt, d.updatedAt)) {
                if (local != null && local.uuid != d.uuid) tx.eliminarAsistencia(local.uuid)
                tx.upsertAsistencia(d.aEntidad())
            }
        }
        for (d in r.encuestas) {
            val local = tx.encuestaPorClave(d.actividadId, d.codigoParticipante)
            if (local == null || debeAplicarRemoto(local.isSynced, local.updatedAt, d.updatedAt)) {
                if (local != null && local.uuid != d.uuid) tx.eliminarEncuesta(local.uuid)
                tx.upsertEncuesta(d.aEntidad())
            }
        }
        sesion.cursorTransacciones = r.serverTime
        r.inscripciones.size + r.asistencias.size + r.encuestas.size
    }

    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(bloque())
        } catch (e: Exception) {
            Result.failure(Exception(e.mensajeAmigable(), e))
        }
    }

    companion object {
        const val LOTE = 150

        // Si el registro local todavía no se envía y es más nuevo, no se pisa con el del servidor
        fun debeAplicarRemoto(localSincronizado: Boolean?, localUpdatedAt: Long?, remotoUpdatedAt: Long): Boolean {
            if (localSincronizado == null || localUpdatedAt == null) return true
            if (localSincronizado) return true
            return remotoUpdatedAt > localUpdatedAt
        }
    }
}

fun ProyectoDto.aEntidad() = ProyectoEntity(id, titulo, descripcion, area, unidadVecinal, fechaInicio, fechaTermino, estado, updatedAt)

fun ActividadDto.aEntidad() = ActividadEntity(
    id, proyectoId, nombre, descripcion, fechaHora, cupos, lugar, latitud, longitud, radioMetros, estado, updatedAt
)

fun AsignacionDto.aEntidad() = AsignacionEntity(id, actividadId, voluntarioId, voluntarioNombre, updatedAt)

fun InscripcionEntity.aDto() = InscripcionDto(
    uuid, actividadId, codigoParticipante, nombreParticipante, tipoParticipante, estado, creadoEn, updatedAt
)

fun InscripcionDto.aEntidad() = InscripcionEntity(
    uuid, actividadId, codigoParticipante, nombreParticipante, tipoParticipante, estado, creadoEn, updatedAt,
    isSynced = true
)

fun AsistenciaEntity.aDto() = AsistenciaDto(
    uuid, actividadId, codigoParticipante, tipoParticipante, metodo, marcadoEn, latitud, longitud,
    distanciaMetros, estadoValidacion, registradoPorId, registradoPorNombre, updatedAt
)

fun AsistenciaDto.aEntidad() = AsistenciaEntity(
    uuid, actividadId, codigoParticipante, tipoParticipante, metodo, marcadoEn, latitud, longitud,
    distanciaMetros, estadoValidacion, registradoPorId ?: 0, registradoPorNombre, updatedAt, isSynced = true
)

fun EncuestaEntity.aDto() = EncuestaDto(uuid, actividadId, codigoParticipante, satisfaccion, utilidad, comentario, enviadoEn, updatedAt)

fun EncuestaDto.aEntidad() = EncuestaEntity(
    uuid, actividadId, codigoParticipante, satisfaccion, utilidad, comentario, enviadoEn, updatedAt, isSynced = true
)
