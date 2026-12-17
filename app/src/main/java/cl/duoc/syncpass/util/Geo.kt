package cl.duoc.syncpass.util

import android.location.Location
import cl.duoc.syncpass.data.model.EstadoValidacion

data class ValidacionUbicacion(val estado: String, val distanciaMetros: Double?)

object Geo {
    // compara el GPS del telefono con el punto de la actividad y revisa si esta dentro del radio
    fun validar(lat: Double?, lon: Double?, latActividad: Double, lonActividad: Double, radioMetros: Int): ValidacionUbicacion {
        if (lat == null || lon == null) return ValidacionUbicacion(EstadoValidacion.SIN_UBICACION, null)
        // Android calcula la distancia en metros y la deja en el arreglo
        val resultado = FloatArray(1)
        Location.distanceBetween(lat, lon, latActividad, lonActividad, resultado)
        val distancia = resultado[0].toDouble()
        val estado = if (distancia <= radioMetros) EstadoValidacion.VALIDA else EstadoValidacion.FUERA_DE_RADIO
        return ValidacionUbicacion(estado, distancia)
    }
}
