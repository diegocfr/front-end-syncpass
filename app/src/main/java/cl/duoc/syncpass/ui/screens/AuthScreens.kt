package cl.duoc.syncpass.ui.screens

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.syncpass.data.model.Rol
import cl.duoc.syncpass.ui.components.BotonGrande
import cl.duoc.syncpass.ui.components.Pagina
import cl.duoc.syncpass.ui.components.SelectorOpciones
import cl.duoc.syncpass.ui.viewmodels.AuthViewModel

private fun correoValido(c: String) = Patterns.EMAIL_ADDRESS.matcher(c.trim()).matches()

@Composable
fun LoginScreen(authViewModel: AuthViewModel, onRegistrarse: () -> Unit) {
    val ocupado = authViewModel.isLoading
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var verClave by rememberSaveable { mutableStateOf(false) }
    var intento by rememberSaveable { mutableStateOf(false) }
    val teclado = LocalSoftwareKeyboardController.current
    val errorCorreo = intento && !correoValido(correo)
    val errorClave = intento && clave.isBlank()

    val ingresar = {
        intento = true
        if (correoValido(correo) && clave.isNotBlank()) {
            teclado?.hide()
            authViewModel.login(correo, clave)
        }
    }

    Pagina {
        Spacer(Modifier.height(24.dp))
        Icon(
            Icons.Default.QrCode2, contentDescription = null,
            modifier = Modifier.size(72.dp).align(Alignment.CenterHorizontally),
            tint = MaterialTheme.colorScheme.primary
        )
        Text("SyncPass", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(
            "Asistencia y encuestas en terreno, con o sin señal",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = correo, onValueChange = { correo = it },
            label = { Text("Correo electrónico") },
            leadingIcon = { Icon(Icons.Default.Email, null) },
            singleLine = true, enabled = !ocupado, isError = errorCorreo,
            supportingText = { if (errorCorreo) Text("Ingresa un correo válido.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = clave, onValueChange = { clave = it },
            label = { Text("Contraseña") },
            leadingIcon = { Icon(Icons.Default.Lock, null) },
            trailingIcon = {
                IconButton(onClick = { verClave = !verClave }) {
                    Icon(
                        if (verClave) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        if (verClave) "Ocultar contraseña" else "Mostrar contraseña"
                    )
                }
            },
            singleLine = true, enabled = !ocupado, isError = errorClave,
            supportingText = { if (errorClave) Text("Ingresa tu contraseña.") },
            visualTransformation = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { ingresar() }),
            modifier = Modifier.fillMaxWidth()
        )
        if (ocupado) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            BotonGrande("Ingresar", { ingresar() }, icono = Icons.AutoMirrored.Filled.Login)
        }
        authViewModel.errorMessage?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        BotonGrande("Crear una cuenta", { authViewModel.limpiarError(); onRegistrarse() }, secundario = true, enabled = !ocupado)
    }
}

@Composable
fun RegisterScreen(authViewModel: AuthViewModel, onVolver: () -> Unit) {
    val ocupado = authViewModel.isLoading
    var nombre by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    var rol by rememberSaveable { mutableStateOf(Rol.ASISTENTE) }
    var codigoDocente by rememberSaveable { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }
    val teclado = LocalSoftwareKeyboardController.current

    val eNombre = intento && nombre.isBlank()
    val eCorreo = intento && !correoValido(correo)
    val eClave = intento && clave.length < 8
    val eConfirmar = intento && confirmar != clave
    val eCodigo = intento && rol == Rol.DOCENTE && codigoDocente.isBlank()

    val registrar = {
        intento = true
        val ok = nombre.isNotBlank() && correoValido(correo) && clave.length >= 8 && confirmar == clave &&
            (rol != Rol.DOCENTE || codigoDocente.isNotBlank())
        if (ok) {
            teclado?.hide()
            authViewModel.registrar(nombre, correo, clave, confirmar, rol, codigoDocente)
        }
    }

    Pagina {
        Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Usa un nombre ficticio o un alias: SyncPass no necesita tu RUT ni datos personales.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = nombre, onValueChange = { nombre = it.take(80) }, label = { Text("Nombre o alias") },
            singleLine = true, enabled = !ocupado, isError = eNombre,
            supportingText = { if (eNombre) Text("Ingresa un nombre.") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = correo, onValueChange = { correo = it }, label = { Text("Correo electrónico") },
            singleLine = true, enabled = !ocupado, isError = eCorreo,
            supportingText = { if (eCorreo) Text("Ingresa un correo válido.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = clave, onValueChange = { clave = it }, label = { Text("Contraseña") },
            singleLine = true, enabled = !ocupado, isError = eClave,
            supportingText = { Text(if (eClave) "Mínimo 8 caracteres." else "Mínimo 8 caracteres.") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = confirmar, onValueChange = { confirmar = it }, label = { Text("Repetir contraseña") },
            singleLine = true, enabled = !ocupado, isError = eConfirmar,
            supportingText = { if (eConfirmar) Text("Las contraseñas no coinciden.") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )

        SelectorOpciones(
            titulo = "¿Cuál es tu perfil?",
            opciones = Rol.entries.map { it.name },
            seleccion = rol.name,
            etiqueta = { Rol.valueOf(it).etiqueta },
            onSeleccion = { rol = Rol.valueOf(it) }
        )
        Text(rol.descripcion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (rol == Rol.DOCENTE) {
            OutlinedTextField(
                value = codigoDocente, onValueChange = { codigoDocente = it }, label = { Text("Código institucional docente") },
                singleLine = true, enabled = !ocupado, isError = eCodigo,
                supportingText = { Text("Lo entrega la coordinación. Evita que cualquiera se cree una cuenta de administrador.") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (ocupado) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            BotonGrande("Crear cuenta", { registrar() }, icono = Icons.Default.PersonAdd)
        }
        authViewModel.errorMessage?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = { authViewModel.limpiarError(); onVolver() }, enabled = !ocupado, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Ya tengo cuenta")
        }
    }
}
