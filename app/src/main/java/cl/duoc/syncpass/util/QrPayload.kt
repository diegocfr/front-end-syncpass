package cl.duoc.syncpass.util

sealed interface ContenidoQr {
    data class Pase(val actividadId: Long, val codigoParticipante: String, val tipoParticipante: String) : ContenidoQr

    data class Actividad(val actividadId: Long) : ContenidoQr

    data object Invalido : ContenidoQr
}

object QrPayload {
    private const val PREFIJO = "SYNCPASS"
    private const val VERSION = "1"
    private val CODIGO = Regex("^[A-Z0-9-]{3,20}$")

    fun pase(actividadId: Long, codigo: String, tipo: String) = "$PREFIJO|PASE|$VERSION|$actividadId|$codigo|$tipo"

    fun actividad(actividadId: Long) = "$PREFIJO|ACT|$VERSION|$actividadId"

    fun leer(texto: String?): ContenidoQr {
        val partes = texto?.trim()?.split("|") ?: return ContenidoQr.Invalido
        if (partes.size < 4 || partes[0] != PREFIJO || partes[2] != VERSION) return ContenidoQr.Invalido
        val actividadId = partes[3].toLongOrNull() ?: return ContenidoQr.Invalido
        return when (partes[1]) {
            "ACT" -> if (partes.size == 4) ContenidoQr.Actividad(actividadId) else ContenidoQr.Invalido
            "PASE" -> {
                if (partes.size != 6 || !CODIGO.matches(partes[4])) return ContenidoQr.Invalido
                ContenidoQr.Pase(actividadId, partes[4], partes[5])
            }
            else -> ContenidoQr.Invalido
        }
    }
}
