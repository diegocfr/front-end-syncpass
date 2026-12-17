package cl.duoc.syncpass.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogoDao {
    @Query("SELECT * FROM proyectos ORDER BY titulo")
    fun observarProyectos(): Flow<List<ProyectoEntity>>

    @Query("SELECT * FROM proyectos WHERE id = :id")
    suspend fun proyecto(id: Long): ProyectoEntity?

    @Query("SELECT * FROM actividades ORDER BY fechaHora")
    fun observarActividades(): Flow<List<ActividadEntity>>

    @Query(
        """SELECT a.* FROM actividades a
           INNER JOIN asignaciones s ON s.actividadId = a.id
           WHERE s.voluntarioId = :voluntarioId ORDER BY a.fechaHora"""
    )
    fun observarActividadesAsignadas(voluntarioId: Long): Flow<List<ActividadEntity>>

    @Query("SELECT * FROM actividades WHERE id = :id")
    fun observarActividad(id: Long): Flow<ActividadEntity?>

    @Query("SELECT * FROM actividades WHERE id = :id")
    suspend fun actividad(id: Long): ActividadEntity?

    @Query("SELECT * FROM asignaciones WHERE actividadId = :actividadId ORDER BY voluntarioNombre")
    fun observarAsignaciones(actividadId: Long): Flow<List<AsignacionEntity>>

    @Upsert
    suspend fun upsertProyectos(lista: List<ProyectoEntity>)

    @Upsert
    suspend fun upsertActividades(lista: List<ActividadEntity>)

    @Upsert
    suspend fun upsertAsignaciones(lista: List<AsignacionEntity>)

    @Query("DELETE FROM proyectos WHERE id = :id")
    suspend fun eliminarProyecto(id: Long)

    @Query("DELETE FROM actividades WHERE id = :id")
    suspend fun eliminarActividad(id: Long)

    @Query("DELETE FROM actividades WHERE proyectoId = :proyectoId")
    suspend fun eliminarActividadesDeProyecto(proyectoId: Long)

    @Query("DELETE FROM asignaciones WHERE id = :id")
    suspend fun eliminarAsignacion(id: Long)

    @Query("DELETE FROM asignaciones WHERE actividadId = :actividadId AND voluntarioId = :voluntarioId")
    suspend fun eliminarAsignacion(actividadId: Long, voluntarioId: Long)
}

@Dao
interface TransaccionDao {
    @Query("SELECT * FROM inscripciones WHERE actividadId = :actividadId AND estado = 'INSCRITO' ORDER BY codigoParticipante")
    fun observarInscritos(actividadId: Long): Flow<List<InscripcionEntity>>

    @Query("SELECT * FROM inscripciones WHERE codigoParticipante = :codigo")
    fun observarInscripcionesDe(codigo: String): Flow<List<InscripcionEntity>>

    @Query("SELECT * FROM asistencias WHERE actividadId = :actividadId ORDER BY marcadoEn DESC")
    fun observarAsistencias(actividadId: Long): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM encuestas WHERE actividadId = :actividadId ORDER BY enviadoEn DESC")
    fun observarEncuestas(actividadId: Long): Flow<List<EncuestaEntity>>

    @Query("SELECT * FROM encuestas WHERE actividadId = :actividadId AND codigoParticipante = :codigo")
    fun observarEncuesta(actividadId: Long, codigo: String): Flow<EncuestaEntity?>

    @Query("SELECT * FROM inscripciones WHERE actividadId = :actividadId AND codigoParticipante = :codigo")
    suspend fun inscripcionPorClave(actividadId: Long, codigo: String): InscripcionEntity?

    @Query("SELECT * FROM asistencias WHERE actividadId = :actividadId AND codigoParticipante = :codigo")
    suspend fun asistenciaPorClave(actividadId: Long, codigo: String): AsistenciaEntity?

    @Query("SELECT * FROM encuestas WHERE actividadId = :actividadId AND codigoParticipante = :codigo")
    suspend fun encuestaPorClave(actividadId: Long, codigo: String): EncuestaEntity?

    @Query("SELECT COUNT(*) FROM inscripciones WHERE actividadId = :actividadId AND estado = 'INSCRITO'")
    suspend fun contarInscritos(actividadId: Long): Int

    @Upsert
    suspend fun upsertInscripcion(i: InscripcionEntity)

    @Upsert
    suspend fun upsertAsistencia(a: AsistenciaEntity)

    @Upsert
    suspend fun upsertEncuesta(e: EncuestaEntity)

    @Query("DELETE FROM inscripciones WHERE uuid = :uuid")
    suspend fun eliminarInscripcion(uuid: String)

    @Query("DELETE FROM asistencias WHERE uuid = :uuid")
    suspend fun eliminarAsistencia(uuid: String)

    @Query("DELETE FROM encuestas WHERE uuid = :uuid")
    suspend fun eliminarEncuesta(uuid: String)

    @Query("SELECT * FROM inscripciones WHERE is_synced = 0 AND sync_error IS NULL ORDER BY updated_at LIMIT :limite")
    suspend fun inscripcionesPendientes(limite: Int): List<InscripcionEntity>

    @Query("SELECT * FROM asistencias WHERE is_synced = 0 AND sync_error IS NULL ORDER BY updated_at LIMIT :limite")
    suspend fun asistenciasPendientes(limite: Int): List<AsistenciaEntity>

    @Query("SELECT * FROM encuestas WHERE is_synced = 0 AND sync_error IS NULL ORDER BY updated_at LIMIT :limite")
    suspend fun encuestasPendientes(limite: Int): List<EncuestaEntity>

    @Query("UPDATE inscripciones SET is_synced = 1, sync_error = NULL WHERE uuid IN (:uuids)")
    suspend fun marcarInscripcionesSincronizadas(uuids: List<String>)

    @Query("UPDATE asistencias SET is_synced = 1, sync_error = NULL WHERE uuid IN (:uuids)")
    suspend fun marcarAsistenciasSincronizadas(uuids: List<String>)

    @Query("UPDATE encuestas SET is_synced = 1, sync_error = NULL WHERE uuid IN (:uuids)")
    suspend fun marcarEncuestasSincronizadas(uuids: List<String>)

    @Query("UPDATE inscripciones SET sync_error = :error WHERE uuid = :uuid")
    suspend fun marcarErrorInscripcion(uuid: String, error: String)

    @Query("UPDATE asistencias SET sync_error = :error WHERE uuid = :uuid")
    suspend fun marcarErrorAsistencia(uuid: String, error: String)

    @Query("UPDATE encuestas SET sync_error = :error WHERE uuid = :uuid")
    suspend fun marcarErrorEncuesta(uuid: String, error: String)

    @Query(
        """SELECT
            (SELECT COUNT(*) FROM inscripciones WHERE is_synced = 0 AND sync_error IS NULL) AS inscripciones,
            (SELECT COUNT(*) FROM asistencias WHERE is_synced = 0 AND sync_error IS NULL) AS asistencias,
            (SELECT COUNT(*) FROM encuestas WHERE is_synced = 0 AND sync_error IS NULL) AS encuestas,
            (SELECT COUNT(*) FROM inscripciones WHERE sync_error IS NOT NULL)
              + (SELECT COUNT(*) FROM asistencias WHERE sync_error IS NOT NULL)
              + (SELECT COUNT(*) FROM encuestas WHERE sync_error IS NOT NULL) AS errores"""
    )
    fun observarResumenCola(): Flow<ResumenCola>
}
