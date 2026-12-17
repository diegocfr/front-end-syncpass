package cl.duoc.syncpass.network

import cl.duoc.syncpass.data.ErrorDto
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException

class ErrorServidor(val codigo: Int, mensaje: String) : Exception(mensaje)

fun Response<*>.mensajeError(): String {
    val delServidor = try {
        errorBody()?.string()?.let { Gson().fromJson(it, ErrorDto::class.java)?.mensaje }
    } catch (e: Exception) {
        null
    }
    return delServidor ?: when (code()) {
        401 -> "Tu sesión expiró. Vuelve a iniciar sesión."
        403 -> "No tienes permiso para esta acción."
        404 -> "No se encontró el registro."
        else -> "Error del servidor: ${code()}"
    }
}

fun <T> Response<T>.cuerpo(): T {
    if (isSuccessful) {
        return body() ?: throw ErrorServidor(code(), "Respuesta vacía del servidor.")
    }
    throw ErrorServidor(code(), mensajeError())
}

fun Response<Unit>.exigirExito() {
    if (!isSuccessful) throw ErrorServidor(code(), mensajeError())
}

fun Throwable.mensajeAmigable(): String = when (this) {
    is ErrorServidor -> message ?: "Error del servidor."
    is IOException -> "Sin conexión con el servidor."
    else -> "Error: ${localizedMessage ?: "inesperado"}"
}

fun Throwable.esFaltaDeConexion() = this is IOException
