package cl.duoc.syncpass.data.model

enum class Rol(val etiqueta: String, val descripcion: String) {
    DOCENTE("Docente (administrador)", "Crea proyectos y actividades, asigna voluntarios y pasa lista."),
    ALUMNO("Alumno (voluntario)", "Registra la asistencia en terreno escaneando QR o pasando lista."),
    ASISTENTE("Asistente (externo)", "Se inscribe, muestra su pase QR y responde la encuesta.");

    companion object {
        fun de(valor: String?): Rol? = entries.firstOrNull { it.name == valor }
    }
}

object TipoParticipante {
    val todos = listOf("VECINO", "ESTUDIANTE", "DOCENTE")
    fun etiqueta(tipo: String) = when (tipo) {
        "ESTUDIANTE" -> "Estudiante"
        "DOCENTE" -> "Docente"
        else -> "Vecino"
    }
}

object EstadoValidacion {
    const val VALIDA = "VALIDA"
    const val FUERA_DE_RADIO = "FUERA_DE_RADIO"
    const val SIN_UBICACION = "SIN_UBICACION"

    fun etiqueta(estado: String) = when (estado) {
        VALIDA -> "Dentro del radio"
        FUERA_DE_RADIO -> "Fuera del radio"
        else -> "Sin GPS"
    }
}

object Estados {
    val proyecto = listOf("PLANIFICADO", "EN_EJECUCION", "FINALIZADO")
    val actividad = listOf("PROGRAMADA", "EN_CURSO", "FINALIZADA", "SUSPENDIDA")
    fun etiqueta(estado: String) = estado.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
}
