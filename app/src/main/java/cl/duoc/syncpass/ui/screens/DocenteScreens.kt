package cl.duoc.syncpass.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.data.local.ActividadEntity
import cl.duoc.syncpass.data.local.ProyectoEntity
import cl.duoc.syncpass.data.model.Estados
import cl.duoc.syncpass.ui.viewmodels.SyncPassViewModel
import cl.duoc.syncpass.ui.components.*
import cl.duoc.syncpass.util.Formatos
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ProyectosScreen(vm: SyncPassViewModel, onProyecto: (Long) -> Unit, onNuevo: () -> Unit) {
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    Pagina {
        Titulo("Proyectos comunitarios", "${proyectos.size} proyectos")
        BotonGrande("Nuevo proyecto", onNuevo, icono = Icons.Default.Add)
        if (proyectos.isEmpty()) MensajeVacio("No hay proyectos todavía.")
        proyectos.forEach { p ->
            Card(onClick = { onProyecto(p.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(p.area.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(p.titulo, style = MaterialTheme.typography.titleLarge)
                    Fila(Icons.Default.HomeWork, p.unidadVecinal)
                    Fila(Icons.Default.DateRange, "${Formatos.fechaIso(p.fechaInicio)} – ${Formatos.fechaIso(p.fechaTermino)}")
                    Fila(Icons.Default.Flag, Estados.etiqueta(p.estado))
                }
            }
        }
    }
}

@Composable
fun ProyectoFormScreen(vm: SyncPassViewModel, proyectoId: Long?, onListo: () -> Unit) {
    val ocupado = vm.isLoading
    var cargado by rememberSaveable { mutableStateOf(proyectoId == null) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var unidad by rememberSaveable { mutableStateOf("") }
    var inicio by rememberSaveable { mutableStateOf("") }
    var termino by rememberSaveable { mutableStateOf("") }
    var estado by rememberSaveable { mutableStateOf("PLANIFICADO") }
    var confirmar by remember { mutableStateOf(false) }

    LaunchedEffect(proyectoId) {
        if (proyectoId != null && !cargado) {
            vm.proyecto(proyectoId)?.let { p: ProyectoEntity ->
                titulo = p.titulo; descripcion = p.descripcion.orEmpty(); area = p.area; unidad = p.unidadVecinal
                inicio = Formatos.fechaIso(p.fechaInicio).replace("—", ""); termino = Formatos.fechaIso(p.fechaTermino).replace("—", "")
                estado = p.estado
            }
            cargado = true
        }
    }

    Pagina {
        Titulo(if (proyectoId == null) "Nuevo proyecto" else "Editar proyecto", "Requiere conexión")
        Campo(titulo, { titulo = it }, "Título")
        Campo(descripcion, { descripcion = it }, "Descripción", lineas = 3)
        Campo(area, { area = it }, "Área temática (ej: Tecnología, Salud)")
        Campo(unidad, { unidad = it }, "Unidad vecinal responsable")
        SelectorFecha("Inicio", inicio) { inicio = it }
        SelectorFecha("Término", termino) { termino = it }
        SelectorOpciones("Estado", Estados.proyecto, estado, Estados::etiqueta) { estado = it }
        BotonGrande(
            "Guardar proyecto",
            { vm.guardarProyecto(proyectoId, titulo, descripcion, area, unidad, inicio, termino, estado, onListo) },
            icono = Icons.Default.Save, enabled = !ocupado && cargado
        )
        if (proyectoId != null) {
            TextButton({ confirmar = true }, enabled = !ocupado, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Eliminar proyecto", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmar && proyectoId != null) {
        DialogoConfirmar(
            "Eliminar proyecto", "También se eliminarán sus actividades.", "Eliminar",
            onConfirmar = { confirmar = false; vm.eliminarProyecto(proyectoId, onListo) },
            onCancelar = { confirmar = false }
        )
    }
}

@Composable
fun ActividadFormScreen(vm: SyncPassViewModel, actividadId: Long?, onListo: () -> Unit) {
    val ocupado = vm.isLoading
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    var cargado by rememberSaveable { mutableStateOf(actividadId == null) }
    var proyectoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    // por defecto: mañana a la misma hora. Se separa en dia ("dd/mm/aaaa") y hora ("hh:mm")
    val manana = Formatos.aEntradaFechaHora(System.currentTimeMillis() + 86_400_000).split(" ")
    var dia by rememberSaveable { mutableStateOf(manana[0]) }
    var hora by rememberSaveable { mutableStateOf(manana[1]) }
    var cupos by rememberSaveable { mutableStateOf("30") }
    var lugar by rememberSaveable { mutableStateOf("") }
    var lat by rememberSaveable { mutableStateOf("") }
    var lon by rememberSaveable { mutableStateOf("") }
    var radio by rememberSaveable { mutableStateOf("300") }
    var estado by rememberSaveable { mutableStateOf("PROGRAMADA") }
    var menu by remember { mutableStateOf(false) }

    PedirPermisoUbicacion()

    LaunchedEffect(actividadId) {
        if (actividadId != null && !cargado) {
            vm.actividad(actividadId).first()?.let { a: ActividadEntity ->
                proyectoId = a.proyectoId; nombre = a.nombre; descripcion = a.descripcion.orEmpty()
                val fh = Formatos.aEntradaFechaHora(a.fechaHora).split(" ")
                dia = fh[0]; hora = fh[1]; cupos = a.cupos.toString(); lugar = a.lugar
                lat = a.latitud.toString(); lon = a.longitud.toString(); radio = a.radioMetros.toString(); estado = a.estado
            }
            cargado = true
        }
    }

    Pagina {
        Titulo(if (actividadId == null) "Nueva actividad" else "Editar actividad", "Requiere conexión")

        Box {
            OutlinedButton({ menu = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(proyectos.firstOrNull { it.id == proyectoId }?.titulo ?: "Seleccionar proyecto…")
            }
            DropdownMenu(menu, { menu = false }) {
                proyectos.forEach { p ->
                    DropdownMenuItem(text = { Text(p.titulo) }, onClick = { proyectoId = p.id; menu = false })
                }
            }
        }
        Campo(nombre, { nombre = it }, "Nombre de la actividad")
        Campo(descripcion, { descripcion = it }, "Descripción", lineas = 3)
        SelectorFecha("Fecha", dia) { dia = it }
        SelectorHora(hora) { hora = it }
        Campo(cupos, { cupos = it.filter(Char::isDigit) }, "Cupos máximos", teclado = KeyboardType.Number)
        Campo(lugar, { lugar = it }, "Recinto / dirección")

        Text("Ubicación del recinto", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Campo(lat, { lat = it }, "Latitud", Modifier.weight(1f), KeyboardType.Decimal)
            Campo(lon, { lon = it }, "Longitud", Modifier.weight(1f), KeyboardType.Decimal)
        }
        // si todavia no hay coordenadas, el mapa parte en Santiago centro
        val latMapa = lat.replace(',', '.').toDoubleOrNull() ?: -33.4489
        val lonMapa = lon.replace(',', '.').toDoubleOrNull() ?: -70.6693
        Text("Toca el mapa para elegir el punto.", style = MaterialTheme.typography.bodySmall)
        MapaLeaflet(latMapa, lonMapa, radio.toIntOrNull() ?: 0) { la, lo ->
            lat = "%.6f".format(Locale.US, la); lon = "%.6f".format(Locale.US, lo)
        }
        BotonGrande("Usar mi ubicación actual", {
            vm.usarMiUbicacion { la, lo -> lat = "%.6f".format(Locale.US, la); lon = "%.6f".format(Locale.US, lo) }
        }, icono = Icons.Default.MyLocation, secundario = true, enabled = !ocupado)
        Campo(radio, { radio = it.filter(Char::isDigit) }, "Radio permitido para marcar (metros)", teclado = KeyboardType.Number)
        SelectorOpciones("Estado", Estados.actividad, estado, Estados::etiqueta) { estado = it }

        BotonGrande(
            "Guardar actividad",
            { vm.guardarActividad(actividadId, proyectoId, nombre, descripcion, "$dia $hora", cupos, lugar, lat, lon, radio, estado, onListo) },
            icono = Icons.Default.Save, enabled = !ocupado && cargado
        )
    }
}

@Composable
fun VoluntariosScreen(vm: SyncPassViewModel, actividadId: Long) {
    val alumnos = vm.alumnos
    val asignados by remember(actividadId) { vm.asignaciones(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val ocupado = vm.isLoading
    val ids = remember(asignados) { asignados.map { it.voluntarioId }.toSet() }

    LaunchedEffect(Unit) { vm.cargarAlumnos() }

    Pagina {
        Titulo("Asignar voluntarios", "${ids.size} asignados")
        if (ocupado && alumnos.isEmpty()) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (!ocupado && alumnos.isEmpty()) {
            MensajeVacio("No se pudo cargar la lista de alumnos. Revisa la conexión.")
            BotonGrande("Reintentar", vm::cargarAlumnos, secundario = true)
        }
        alumnos.forEach { al ->
            val asignado = al.id in ids
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(al.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(al.codigoParticipante.orEmpty(), style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = asignado,
                        onCheckedChange = { vm.cambiarAsignacion(actividadId, al, it) },
                        enabled = !ocupado,
                        modifier = Modifier.semantics { contentDescription = "Asignar a ${al.nombre}" }
                    )
                }
            }
        }
    }
}

// Indicadores de la actividad: se calculan con los datos guardados en Room
@Composable
fun IndicadoresScreen(vm: SyncPassViewModel, actividadId: Long) {
    val actividad by remember(actividadId) { vm.actividad(actividadId) }.collectAsStateWithLifecycle(null)
    val inscritos by remember(actividadId) { vm.inscritos(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val asistencias by remember(actividadId) { vm.asistencias(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val encuestas by remember(actividadId) { vm.encuestas(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val a = actividad ?: return

    // trae lo ultimo que registraron los otros telefonos
    LaunchedEffect(actividadId) { vm.sincronizarAhora() }

    Pagina {
        Titulo("Indicadores", a.nombre)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Asistencia", style = MaterialTheme.typography.titleMedium)
                Dato("Inscritos", "${inscritos.size}")
                Dato("Presentes", "${asistencias.size} de ${a.cupos} cupos")
                Dato("Quórum", "${asistencias.size * 100 / a.cupos} %")
                LinearProgressIndicator(
                    progress = { asistencias.size.toFloat() / a.cupos },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Satisfacción", style = MaterialTheme.typography.titleMedium)
                Dato("Encuestas respondidas", "${encuestas.size}")
                if (encuestas.isNotEmpty()) {
                    Dato("Satisfacción promedio", "%.1f de 5".format(encuestas.map { it.satisfaccion }.average()))
                    Dato("Utilidad promedio", "%.1f de 5".format(encuestas.map { it.utilidad }.average()))
                }
            }
        }
        val comentarios = encuestas.filter { !it.comentario.isNullOrBlank() }
        if (comentarios.isNotEmpty()) {
            Text("Comentarios", style = MaterialTheme.typography.titleMedium)
            comentarios.forEach { e ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${e.codigoParticipante} · ${e.satisfaccion} estrellas", style = MaterialTheme.typography.labelLarge)
                        Text(e.comentario.orEmpty())
                    }
                }
            }
        }
    }
}

@Composable
private fun Campo(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    teclado: KeyboardType = KeyboardType.Text,
    lineas: Int = 1
) {
    OutlinedTextField(
        value = valor, onValueChange = alCambiar, label = { Text(etiqueta) },
        singleLine = lineas == 1, minLines = lineas,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        modifier = modifier
    )
}

// Boton que abre un calendario para elegir la fecha. La fecha se guarda como "dd/mm/aaaa".
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorFecha(etiqueta: String, valor: String, modifier: Modifier = Modifier.fillMaxWidth(), alCambiar: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    val formato = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    OutlinedButton({ abierto = true }, modifier.heightIn(min = 56.dp)) {
        Icon(Icons.Default.CalendarMonth, null)
        Spacer(Modifier.width(8.dp))
        Text(if (valor.isBlank()) etiqueta else "$etiqueta: $valor")
    }

    if (abierto) {
        // el DatePicker trabaja en milisegundos (UTC), por eso se convierte
        val inicial = try {
            LocalDate.parse(valor, formato).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        } catch (_: Exception) {
            null
        }
        val estado = rememberDatePickerState(initialSelectedDateMillis = inicial)
        DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton({
                    estado.selectedDateMillis?.let {
                        alCambiar(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().format(formato))
                    }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton({ abierto = false }) { Text("Cancelar") } }
        ) {
            DatePicker(estado)
        }
    }
}

// Boton que abre un reloj para elegir la hora. La hora se guarda como "hh:mm".
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorHora(valor: String, modifier: Modifier = Modifier.fillMaxWidth(), alCambiar: (String) -> Unit) {
    var abierto by remember { mutableStateOf(false) }

    OutlinedButton({ abierto = true }, modifier.heightIn(min = 56.dp)) {
        Icon(Icons.Default.Schedule, null)
        Spacer(Modifier.width(8.dp))
        Text("Hora: $valor")
    }

    if (abierto) {
        val partes = valor.split(":")
        val estado = rememberTimePickerState(
            initialHour = partes.getOrNull(0)?.toIntOrNull() ?: 10,
            initialMinute = partes.getOrNull(1)?.toIntOrNull() ?: 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton({
                    alCambiar("%02d:%02d".format(estado.hour, estado.minute))
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton({ abierto = false }) { Text("Cancelar") } },
            text = { TimePicker(estado) }
        )
    }
}
