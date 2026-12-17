package cl.duoc.syncpass.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatos {
    private val zona: ZoneId get() = ZoneId.systemDefault()
    private val es = Locale.forLanguageTag("es-CL")
    private val fechaHora = DateTimeFormatter.ofPattern("EEE dd/MM/yyyy · HH:mm", es)
    private val hora = DateTimeFormatter.ofPattern("HH:mm:ss", es)
    private val fechaCorta = DateTimeFormatter.ofPattern("dd/MM/yyyy", es)
    private val entradaFechaHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    fun fechaHora(epoch: Long): String = fechaHora.format(Instant.ofEpochMilli(epoch).atZone(zona))
    fun hora(epoch: Long): String = hora.format(Instant.ofEpochMilli(epoch).atZone(zona))

    fun fechaIso(iso: String?): String = try {
        if (iso.isNullOrBlank()) "—" else fechaCorta.format(LocalDate.parse(iso))
    } catch (_: Exception) {
        iso.orEmpty()
    }

    fun aIso(dma: String): String? = try {
        LocalDate.parse(dma.trim(), fechaCorta).toString()
    } catch (_: Exception) {
        null
    }

    fun aEntradaFechaHora(epoch: Long): String = entradaFechaHora.format(Instant.ofEpochMilli(epoch).atZone(zona))
    fun deEntradaFechaHora(texto: String): Long? = try {
        LocalDateTime.parse(texto.trim(), entradaFechaHora).atZone(zona).toInstant().toEpochMilli()
    } catch (_: Exception) {
        null
    }

    fun haceCuanto(epoch: Long, ahora: Long = System.currentTimeMillis()): String {
        if (epoch <= 0) return "nunca"
        val min = (ahora - epoch) / 60_000
        return when {
            min < 1 -> "hace un momento"
            min < 60 -> "hace $min min"
            min < 1440 -> "hace ${min / 60} h"
            else -> fechaHora(epoch)
        }
    }
}
