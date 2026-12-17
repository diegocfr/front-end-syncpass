package cl.duoc.syncpass.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.data.Sesion
import cl.duoc.syncpass.data.local.AsistenciaEntity
import cl.duoc.syncpass.data.model.TipoParticipante
import cl.duoc.syncpass.ui.viewmodels.SyncPassViewModel
import cl.duoc.syncpass.ui.components.*
import cl.duoc.syncpass.util.Formatos
import cl.duoc.syncpass.util.QrPayload
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AsistenciaScreen(vm: SyncPassViewModel, actividadId: Long) {
    val actividad by remember(actividadId) { vm.actividad(actividadId) }.collectAsStateWithLifecycle(null)
    val inscritos by remember(actividadId) { vm.inscritos(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val asistencias by remember(actividadId) { vm.asistencias(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val porCodigo = remember(asistencias) { asistencias.associateBy { it.codigoParticipante } }
    var codigoManual by rememberSaveable { mutableStateOf("") }
    var tipoManual by rememberSaveable { mutableStateOf("VECINO") }

    PedirPermisoUbicacion()

    val a = actividad ?: run { MensajeVacio("Cargando…"); return }

    val escanear = rememberEscanerQr("Apunta al pase QR del asistente") { texto ->
        vm.procesarPaseEscaneado(a, texto)
    }

    Pagina {
        Titulo("Asistencia", a.nombre)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Contador("Inscritos", inscritos.size, Modifier.weight(1f))
            Contador("Presentes", asistencias.size, Modifier.weight(1f))
            Contador("Cupos", a.cupos, Modifier.weight(1f))
        }

        BotonGrande("Escanear pase QR", escanear, icono = Icons.Default.QrCodeScanner)

        HorizontalDivider()
        Text("Pasar lista", style = MaterialTheme.typography.titleLarge)
        if (inscritos.isEmpty()) MensajeVacio("No hay inscritos descargados para esta actividad.")
        inscritos.forEach { i ->
            val marca = porCodigo[i.codigoParticipante]
            FilaParticipante(
                codigo = i.codigoParticipante,
                detalle = listOfNotNull(i.nombreParticipante, TipoParticipante.etiqueta(i.tipoParticipante)).joinToString(" · "),
                asistencia = marca,
                onPresente = { vm.marcarAsistenciaManual(a, i.codigoParticipante, i.tipoParticipante) }
            )
        }

        HorizontalDivider()
        Text("Llegó sin inscripción", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = codigoManual,
            onValueChange = { codigoManual = it.uppercase(Locale.ROOT).take(20) },
            label = { Text("Código del participante") },
            placeholder = { Text("Ej: P-0004 o INV-01") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )
        SelectorOpciones("Tipo", TipoParticipante.todos, tipoManual, TipoParticipante::etiqueta) { tipoManual = it }
        BotonGrande("Registrar asistencia", {
            vm.marcarAsistenciaManual(a, codigoManual, tipoManual)
            codigoManual = ""
        }, icono = Icons.Default.PersonAddAlt1, secundario = true, enabled = codigoManual.length >= 3)

        val sinInscripcion = asistencias.filter { m -> inscritos.none { it.codigoParticipante == m.codigoParticipante } }
        if (sinInscripcion.isNotEmpty()) {
            Text("Registrados sin inscripción previa", style = MaterialTheme.typography.titleMedium)
            sinInscripcion.forEach { m ->
                FilaParticipante(m.codigoParticipante, TipoParticipante.etiqueta(m.tipoParticipante), m) {}
            }
        }
    }
}

@Composable
private fun Contador(titulo: String, valor: Int, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valor.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(titulo, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun FilaParticipante(codigo: String, detalle: String, asistencia: AsistenciaEntity?, onPresente: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(codigo, style = MaterialTheme.typography.titleMedium)
                Text(detalle, style = MaterialTheme.typography.bodySmall)
                if (asistencia != null) {
                    Text(
                        "${asistencia.metodo} · ${Formatos.hora(asistencia.marcadoEn)}" +
                            (asistencia.distanciaMetros?.let { " · ${it.roundToInt()} m" } ?: ""),
                        style = MaterialTheme.typography.bodySmall
                    )
                    EtiquetaValidacion(asistencia.estadoValidacion)
                }
            }
            if (asistencia == null) {
                FilledTonalButton(onPresente, Modifier.heightIn(min = 48.dp)) { Text("Presente") }
            } else {
                IconoSync(asistencia.isSynced, asistencia.syncError)
            }
        }
    }
}

@Composable
fun QrActividadScreen(vm: SyncPassViewModel, actividadId: Long) {
    val actividad by remember(actividadId) { vm.actividad(actividadId) }.collectAsStateWithLifecycle(null)
    val a = actividad ?: return
    Pagina {
        Titulo("QR de la actividad", a.nombre)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QrImagen(QrPayload.actividad(a.id), "Código QR de la actividad ${a.nombre}", 300.dp)
        }
        Text(
            "Al terminar, pide a los asistentes que escaneen este código desde su app para responder la encuesta en el momento.",
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PaseScreen(vm: SyncPassViewModel, sesion: Sesion, actividadId: Long) {
    val actividad by remember(actividadId) { vm.actividad(actividadId) }.collectAsStateWithLifecycle(null)
    val mias by remember(sesion.codigoParticipante) { vm.misInscripciones(sesion.codigoParticipante) }.collectAsStateWithLifecycle(emptyList())
    val a = actividad ?: return
    val inscripcion = mias.firstOrNull { it.actividadId == actividadId && it.estado == "INSCRITO" }

    Pagina {
        Titulo("Mi pase", a.nombre)
        if (inscripcion == null) {
            MensajeVacio("Primero debes inscribirte en esta actividad.")
            return@Pagina
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            QrImagen(
                QrPayload.pase(a.id, sesion.codigoParticipante, inscripcion.tipoParticipante),
                "Pase QR de ${sesion.codigoParticipante}", 300.dp
            )
        }
        Text(sesion.codigoParticipante, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(
            "Muestra este código en la entrada. Funciona sin internet. Sube el brillo de la pantalla si cuesta leerlo.",
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
        Fila(Icons.Default.Event, Formatos.fechaHora(a.fechaHora))
        Fila(Icons.Default.Place, a.lugar)
    }
}

@Composable
fun EncuestaScreen(vm: SyncPassViewModel, sesion: Sesion, actividadId: Long, onEnviada: () -> Unit) {
    val actividad by remember(actividadId) { vm.actividad(actividadId) }.collectAsStateWithLifecycle(null)
    val ocupado = vm.isLoading
    val previa by remember(actividadId, sesion.codigoParticipante) {
        vm.miEncuesta(actividadId, sesion.codigoParticipante)
    }.collectAsStateWithLifecycle(null)

    var estrellas by rememberSaveable { mutableIntStateOf(0) }
    var utilidad by rememberSaveable { mutableIntStateOf(0) }
    var comentario by rememberSaveable { mutableStateOf("") }
    var precargado by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(previa) {
        val p = previa
        if (p != null && !precargado) {
            estrellas = p.satisfaccion; utilidad = p.utilidad; comentario = p.comentario.orEmpty(); precargado = true
        }
    }

    val a = actividad ?: run { MensajeVacio("Actividad no disponible. Sincroniza e inténtalo de nuevo."); return }

    Pagina {
        Titulo("¿Cómo te fue?", a.nombre)
        if (previa != null) Text("Ya respondiste esta encuesta; puedes cambiar tu respuesta.", color = MaterialTheme.colorScheme.primary)

        Text("Satisfacción con la actividad", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (n in 1..5) {
                IconButton(onClick = { estrellas = n }, modifier = Modifier.size(56.dp)) {
                    Icon(
                        if (n <= estrellas) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "$n de 5 estrellas",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        Text("¿Qué tan útil te resultó?", style = MaterialTheme.typography.titleMedium)
        val etiquetas = listOf("Nada", "Poco", "Algo", "Útil", "Muy útil")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            etiquetas.forEachIndexed { i, t ->
                FilterChip(
                    selected = utilidad == i + 1,
                    onClick = { utilidad = i + 1 },
                    label = { Text(t, maxLines = 1) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                )
            }
        }

        OutlinedTextField(
            value = comentario, onValueChange = { comentario = it.take(300) },
            label = { Text("Comentario (opcional)") }, minLines = 3, maxLines = 5,
            supportingText = { Text("${comentario.length}/300") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth()
        )
        BotonGrande(
            "Enviar opinión",
            { vm.enviarEncuesta(a.id, estrellas, utilidad, comentario, onEnviada) },
            icono = Icons.AutoMirrored.Filled.Send,
            enabled = !ocupado && estrellas > 0 && utilidad > 0
        )
        Text(
            "Si no hay señal, tu respuesta se guarda y se envía sola después.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
