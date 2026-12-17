package cl.duoc.syncpass.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "proyectos")
data class ProyectoEntity(
    @PrimaryKey val id: Long,
    val titulo: String,
    val descripcion: String?,
    val area: String,
    val unidadVecinal: String,
    val fechaInicio: String?,
    val fechaTermino: String?,
    val estado: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "actividades", indices = [Index("proyectoId")])
data class ActividadEntity(
    @PrimaryKey val id: Long,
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
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(tableName = "asignaciones", indices = [Index("actividadId"), Index("voluntarioId")])
data class AsignacionEntity(
    @PrimaryKey val id: Long,
    val actividadId: Long,
    val voluntarioId: Long,
    val voluntarioNombre: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "inscripciones",
    indices = [Index(value = ["actividadId", "codigoParticipante"], unique = true)]
)
data class InscripcionEntity(
    @PrimaryKey val uuid: String,
    val actividadId: Long,
    val codigoParticipante: String,
    val nombreParticipante: String?,
    val tipoParticipante: String,
    val estado: String,
    val creadoEn: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false,
    @ColumnInfo(name = "sync_error") val syncError: String? = null
)

@Entity(
    tableName = "asistencias",
    indices = [Index(value = ["actividadId", "codigoParticipante"], unique = true)]
)
data class AsistenciaEntity(
    @PrimaryKey val uuid: String,
    val actividadId: Long,
    val codigoParticipante: String,
    val tipoParticipante: String,
    val metodo: String,
    val marcadoEn: Long,
    val latitud: Double?,
    val longitud: Double?,
    val distanciaMetros: Double?,
    val estadoValidacion: String,
    val registradoPorId: Long,
    val registradoPorNombre: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false,
    @ColumnInfo(name = "sync_error") val syncError: String? = null
)

@Entity(
    tableName = "encuestas",
    indices = [Index(value = ["actividadId", "codigoParticipante"], unique = true)]
)
data class EncuestaEntity(
    @PrimaryKey val uuid: String,
    val actividadId: Long,
    val codigoParticipante: String,
    val satisfaccion: Int,
    val utilidad: Int,
    val comentario: String?,
    val enviadoEn: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false,
    @ColumnInfo(name = "sync_error") val syncError: String? = null
)

data class ResumenCola(
    val inscripciones: Int = 0,
    val asistencias: Int = 0,
    val encuestas: Int = 0,
    val errores: Int = 0
) {
    val total get() = inscripciones + asistencias + encuestas
}
