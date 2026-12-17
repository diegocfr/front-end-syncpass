package cl.duoc.syncpass.ui.viewmodels

import android.app.Application
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.SyncPassApplication
import cl.duoc.syncpass.data.Sesion
import cl.duoc.syncpass.data.model.Rol
import cl.duoc.syncpass.sync.SyncScheduler
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repositorio = (app as SyncPassApplication).container.repositorio

    val sesion: StateFlow<Sesion?> = repositorio.sesionActual

    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Ingresa correo y contraseña"
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            errorMessage = "Ingresa un correo válido"
            return
        }

        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            repositorio.login(email, password)
                .onSuccess { despuesDeEntrar() }
                .onFailure { errorMessage = it.message }
            isLoading = false
        }
    }

    fun registrar(nombre: String, email: String, password: String, confirmar: String, rol: Rol, codigoDocente: String) {
        when {
            nombre.isBlank() || email.isBlank() || password.isBlank() -> {
                errorMessage = "Completa todos los campos"
                return
            }
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> {
                errorMessage = "Ingresa un correo válido"
                return
            }
            password.length < 8 -> {
                errorMessage = "La contraseña debe tener al menos 8 caracteres"
                return
            }
            password != confirmar -> {
                errorMessage = "Las contraseñas no coinciden"
                return
            }
            rol == Rol.DOCENTE && codigoDocente.isBlank() -> {
                errorMessage = "Ingresa el código institucional docente"
                return
            }
        }

        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            val codigo = if (rol == Rol.DOCENTE) codigoDocente.trim() else null
            repositorio.registrar(nombre, email, password, rol.name, codigo)
                .onSuccess { despuesDeEntrar() }
                .onFailure { errorMessage = it.message }
            isLoading = false
        }
    }

    private fun despuesDeEntrar() {
        SyncScheduler.programarPeriodica(getApplication())
        viewModelScope.launch { repositorio.sincronizar() }
    }

    fun cerrarSesion() {
        viewModelScope.launch {
            SyncScheduler.cancelar(getApplication())
            repositorio.cerrarSesion()
        }
    }

    fun limpiarError() {
        errorMessage = null
    }
}
