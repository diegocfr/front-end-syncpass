package cl.duoc.syncpass.data

data class LoginRequest(val email: String, val password: String)

data class RegisterRequest(
    val nombre: String,
    val email: String,
    val password: String,
    val rol: String,
    val codigoDocente: String?
)

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,
    val codigoParticipante: String?
)

data class AuthResponse(val token: String, val expiraEn: Long, val usuario: UsuarioDto)

data class ProyectoDto(
    val id: Long,
    val titulo: String,
    val descripcion: String?,
    val area: String,
    val unidadVecinal: String,
    val fechaInicio: String?,
    val fechaTermino: String?,
    val estado: String,
    val updatedAt: Long,
    val eliminado: Boolean
)

data class ProyectoRequest(
    val titulo: String,
    val descripcion: String?,
    val area: String,
    val unidadVecinal: String,
    val fechaInicio: String?,
    val fechaTermino: String?,
    val estado: String
)

data class ActividadDto(
    val id: Long,
    val proyectoId: Long,
    val nombre: String,
    val descripcion: String?,
    val fechaHora: Long,
    val cupos: Int,
    val lugar: String,
    val latitud: Double,
    val longitud: Double,
    val radioMetros: Int,
    val estado: String,
    val updatedAt: Long,
    val eliminado: Boolean
)

data class ActividadRequest(
    val proyectoId: Long,
    val nombre: String,
    val descripcion: String?,
    val fechaHora: Long,
    val cupos: Int,
    val lugar: String,
    val latitud: Double,
    val longitud: Double,
    val radioMetros: Int,
    val estado: String
)

data class AsignacionDto(
    val id: Long,
    val actividadId: Long,
    val voluntarioId: Long,
    val voluntarioNombre: String,
    val updatedAt: Long,
    val eliminado: Boolean
)

data class AsignacionRequest(val voluntarioId: Long, val voluntarioNombre: String)

data class CatalogoResponse(
    val serverTime: Long,
    val proyectos: List<ProyectoDto>,
    val actividades: List<ActividadDto>,
    val asignaciones: List<AsignacionDto>
)

data class InscripcionDto(
    val uuid: String,
    val actividadId: Long,
    val codigoParticipante: String,
    val nombreParticipante: String?,
    val tipoParticipante: String,
    val estado: String,
    val creadoEn: Long,
    val updatedAt: Long,
    val serverUpdatedAt: Long = 0
)

data class AsistenciaDto(
    val uuid: String,
    val actividadId: Long,
    val codigoParticipante: String,
    val tipoParticipante: String,
    val metodo: String,
    val marcadoEn: Long,
    val latitud: Double?,
    val longitud: Double?,
    val distanciaMetros: Double?,
    val estadoValidacion: String,
    val registradoPorId: Long?,
    val registradoPorNombre: String?,
    val updatedAt: Long,
    val serverUpdatedAt: Long = 0
)

data class EncuestaDto(
    val uuid: String,
    val actividadId: Long,
    val codigoParticipante: String,
    val satisfaccion: Int,
    val utilidad: Int,
    val comentario: String?,
    val enviadoEn: Long,
    val updatedAt: Long,
    val serverUpdatedAt: Long = 0
)

data class PushRequest(
    val inscripciones: List<InscripcionDto>,
    val asistencias: List<AsistenciaDto>,
    val encuestas: List<EncuestaDto>
)

data class ResultadoItem(
    val uuid: String,
    val tipo: String,
    val resultado: String,
    val uuidServidor: String?,
    val mensaje: String?
)

data class PushResponse(val serverTime: Long, val recibidos: Int, val resultados: List<ResultadoItem>)

data class PullResponse(
    val serverTime: Long,
    val inscripciones: List<InscripcionDto>,
    val asistencias: List<AsistenciaDto>,
    val encuestas: List<EncuestaDto>
)

data class ErrorDto(val status: Int?, val mensaje: String?)
