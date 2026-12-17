package cl.duoc.syncpass.network

import cl.duoc.syncpass.data.*
import retrofit2.Response
import retrofit2.http.*

interface AutenticacionApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun registrar(@Body request: RegisterRequest): Response<AuthResponse>

    @GET("api/usuarios")
    suspend fun getUsuarios(
        @Header("Authorization") token: String,
        @Query("rol") rol: String
    ): Response<List<UsuarioDto>>
}

interface ActividadesApiService {
    @GET("api/catalogo")
    suspend fun getCatalogo(
        @Header("Authorization") token: String,
        @Query("since") desde: Long
    ): Response<CatalogoResponse>

    @POST("api/proyectos")
    suspend fun crearProyecto(
        @Header("Authorization") token: String,
        @Body request: ProyectoRequest
    ): Response<ProyectoDto>

    @PUT("api/proyectos/{id}")
    suspend fun editarProyecto(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: ProyectoRequest
    ): Response<ProyectoDto>

    @DELETE("api/proyectos/{id}")
    suspend fun eliminarProyecto(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): Response<Unit>

    @POST("api/actividades")
    suspend fun crearActividad(
        @Header("Authorization") token: String,
        @Body request: ActividadRequest
    ): Response<ActividadDto>

    @PUT("api/actividades/{id}")
    suspend fun editarActividad(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body request: ActividadRequest
    ): Response<ActividadDto>

    @DELETE("api/actividades/{id}")
    suspend fun eliminarActividad(
        @Header("Authorization") token: String,
        @Path("id") id: Long
    ): Response<Unit>

    @POST("api/actividades/{id}/voluntarios")
    suspend fun asignarVoluntario(
        @Header("Authorization") token: String,
        @Path("id") actividadId: Long,
        @Body request: AsignacionRequest
    ): Response<AsignacionDto>

    @DELETE("api/actividades/{id}/voluntarios/{voluntarioId}")
    suspend fun quitarVoluntario(
        @Header("Authorization") token: String,
        @Path("id") actividadId: Long,
        @Path("voluntarioId") voluntarioId: Long
    ): Response<Unit>
}

interface SincronizacionApiService {
    @POST("api/sync/push")
    suspend fun push(
        @Header("Authorization") token: String,
        @Body request: PushRequest
    ): Response<PushResponse>

    @GET("api/sync/pull")
    suspend fun pull(
        @Header("Authorization") token: String,
        @Query("since") desde: Long
    ): Response<PullResponse>
}
