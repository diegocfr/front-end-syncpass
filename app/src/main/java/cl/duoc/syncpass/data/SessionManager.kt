package cl.duoc.syncpass.data

import android.content.Context
import androidx.core.content.edit
import cl.duoc.syncpass.data.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Sesion(
    val token: String,
    val expiraEn: Long,
    val usuarioId: Long,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val codigoParticipante: String
)

class SessionManager(contexto: Context) {
    private val prefs = contexto.getSharedPreferences("syncpass_sesion", Context.MODE_PRIVATE)

    private val _sesion = MutableStateFlow(leer())
    val sesion: StateFlow<Sesion?> = _sesion.asStateFlow()

    private val _ultimaSync = MutableStateFlow(prefs.getLong(K_ULTIMA_SYNC, 0L))
    val ultimaSync: StateFlow<Long> = _ultimaSync.asStateFlow()

    val token: String? get() = _sesion.value?.token

    fun guardar(r: AuthResponse) {
        val rol = Rol.de(r.usuario.rol) ?: throw IllegalStateException("Rol desconocido: ${r.usuario.rol}")
        val nueva = Sesion(
            token = r.token,
            expiraEn = r.expiraEn,
            usuarioId = r.usuario.id,
            nombre = r.usuario.nombre,
            email = r.usuario.email,
            rol = rol,
            codigoParticipante = r.usuario.codigoParticipante ?: "P-%04d".format(r.usuario.id)
        )
        prefs.edit {
            putString(K_TOKEN, nueva.token)
            putLong(K_EXPIRA, nueva.expiraEn)
            putLong(K_ID, nueva.usuarioId)
            putString(K_NOMBRE, nueva.nombre)
            putString(K_EMAIL, nueva.email)
            putString(K_ROL, nueva.rol.name)
            putString(K_CODIGO, nueva.codigoParticipante)
        }
        _sesion.value = nueva
    }

    fun cerrar() {
        prefs.edit { clear() }
        _sesion.value = null
        _ultimaSync.value = 0L
    }

    fun expirar() {
        prefs.edit { remove(K_TOKEN) }
        _sesion.value = null
    }

    var cursorCatalogo: Long
        get() = prefs.getLong(K_CURSOR_CATALOGO, 0L)
        set(v) = prefs.edit { putLong(K_CURSOR_CATALOGO, v) }

    var cursorTransacciones: Long
        get() = prefs.getLong(K_CURSOR_PULL, 0L)
        set(v) = prefs.edit { putLong(K_CURSOR_PULL, v) }

    fun registrarSyncExitosa(cuando: Long) {
        prefs.edit { putLong(K_ULTIMA_SYNC, cuando) }
        _ultimaSync.value = cuando
    }

    private fun leer(): Sesion? {
        val token = prefs.getString(K_TOKEN, null) ?: return null
        val expira = prefs.getLong(K_EXPIRA, 0L)
        if (expira < System.currentTimeMillis()) return null
        val rol = Rol.de(prefs.getString(K_ROL, null)) ?: return null
        return Sesion(
            token = token,
            expiraEn = expira,
            usuarioId = prefs.getLong(K_ID, 0L),
            nombre = prefs.getString(K_NOMBRE, "").orEmpty(),
            email = prefs.getString(K_EMAIL, "").orEmpty(),
            rol = rol,
            codigoParticipante = prefs.getString(K_CODIGO, "").orEmpty()
        )
    }

    private companion object {
        const val K_TOKEN = "token"
        const val K_EXPIRA = "expira"
        const val K_ID = "usuario_id"
        const val K_NOMBRE = "nombre"
        const val K_EMAIL = "email"
        const val K_ROL = "rol"
        const val K_CODIGO = "codigo"
        const val K_CURSOR_CATALOGO = "cursor_catalogo"
        const val K_CURSOR_PULL = "cursor_transacciones"
        const val K_ULTIMA_SYNC = "ultima_sync"
    }
}
