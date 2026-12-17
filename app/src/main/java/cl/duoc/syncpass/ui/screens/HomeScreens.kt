package cl.duoc.syncpass.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.data.Sesion
import cl.duoc.syncpass.data.local.ActividadEntity
import cl.duoc.syncpass.data.local.ProyectoEntity
import cl.duoc.syncpass.data.local.ResumenCola
import cl.duoc.syncpass.data.model.Estados
import cl.duoc.syncpass.data.model.Rol
import cl.duoc.syncpass.data.model.TipoParticipante
import cl.duoc.syncpass.ui.viewmodels.AuthViewModel
import cl.duoc.syncpass.ui.viewmodels.SyncPassViewModel
import cl.duoc.syncpass.ui.components.*
import cl.duoc.syncpass.util.Formatos

@Composable
fun HomeScreen(
    vm: SyncPassViewModel,
    sesion: Sesion,
    onActividad: (Long) -> Unit,
    onProyectos: () -> Unit,
    onNuevaActividad: () -> Unit,
    onEncuesta: (Long) -> Unit
) {
    val actividades by remember(sesion.usuarioId) { vm.actividadesPara(sesion) }.collectAsStateWithLifecycle(emptyList())
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val nombres = remember(proyectos) { proyectos.associate { it.id to it.titulo } }
    val escanearActividad = rememberEscanerQr("Escanea el QR de la actividad para responder la encuesta") { texto ->
        vm.procesarQrActividad(texto, onEncuesta)
    }

    Pagina {
        Titulo("Hola, ${sesion.nombre}", sesion.rol.etiqueta)

        when (sesion.rol) {
            Rol.DOCENTE -> {
                BotonGrande("Proyectos comunitarios", onProyectos, icono = Icons.Default.Folder)
                BotonGrande("Nueva actividad", onNuevaActividad, icono = Icons.Default.AddCircle, secundario = true)
            }
            Rol.ALUMNO -> Text("Estas son las actividades donde te asignaron como voluntario. Entra a una para registrar asistencia.")
            Rol.ASISTENTE -> {
                BotonGrande("Escanear QR de la actividad", escanearActividad, icono = Icons.Default.QrCodeScanner)
                Text("Al terminar el taller, escanea el QR que muestra el equipo para dejar tu opinión.", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Text(
            if (sesion.rol == Rol.ALUMNO) "Mis actividades asignadas" else "Actividades",
            style = MaterialTheme.typography.titleLarge
        )
        if (actividades.isEmpty()) {
            MensajeVacio(
                if (sesion.rol == Rol.ALUMNO) "Aún no tienes actividades asignadas. Si el docente ya te asignó, ve a Sincronizar."
                else "No hay actividades guardadas en el teléfono. Ve a Sincronizar para descargarlas."
            )
        }
        actividades.forEach { a -> TarjetaActividad(a, nombres[a.proyectoId]) { onActividad(a.id) } }
    }
}

@Composable
fun DetalleActividadScreen(
    vm: SyncPassViewModel,
    sesion: Sesion,
    actividadId: Long,
    onAsistencia: () -> Unit,
    onQrActividad: () -> Unit,
    onVoluntarios: () -> Unit,
    onIndicadores: () -> Unit,
    onEditar: () -> Unit,
    onPase: () -> Unit,
    onEncuesta: () -> Unit,
    onEliminada: () -> Unit
) {
    val actividad by remember(actividadId) { vm.actividad(actividadId) }.collectAsStateWithLifecycle(null)
    val voluntarios by remember(actividadId) { vm.asignaciones(actividadId) }.collectAsStateWithLifecycle(emptyList())
    val ocupado = vm.isLoading
    var proyecto by remember { mutableStateOf<ProyectoEntity?>(null) }
    var confirmarEliminar by remember { mutableStateOf(false) }

    val a = actividad ?: run {
        MensajeVacio("Cargando actividad…")
        return
    }
    LaunchedEffect(a.proyectoId) { proyecto = vm.proyecto(a.proyectoId) }

    val escanearActividad = rememberEscanerQr("Escanea el QR de la actividad") { texto ->
        vm.procesarQrActividad(texto) { onEncuesta() }
    }

    Pagina {
        proyecto?.let { Text(it.titulo.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
        Titulo(a.nombre, Estados.etiqueta(a.estado))
        a.descripcion?.takeIf { it.isNotBlank() }?.let { Text(it) }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Fila(Icons.Default.Event, Formatos.fechaHora(a.fechaHora))
                Fila(Icons.Default.Place, a.lugar)
                Fila(Icons.Default.MyLocation, "%.5f, %.5f · radio %d m".format(a.latitud, a.longitud, a.radioMetros))
                Fila(Icons.Default.Groups, "${a.cupos} cupos")
                proyecto?.let { Fila(Icons.Default.HomeWork, it.unidadVecinal) }
                if (voluntarios.isNotEmpty()) Fila(Icons.Default.Badge, "Voluntarios: " + voluntarios.joinToString { it.voluntarioNombre })
            }
        }
        // mapa con el recinto y el radio permitido para marcar asistencia
        MapaLeaflet(a.latitud, a.longitud, a.radioMetros)

        when (sesion.rol) {
            Rol.DOCENTE -> {
                BotonGrande("Asistencia: escanear y pasar lista", onAsistencia, icono = Icons.Default.HowToReg)
                BotonGrande("Mostrar QR de la actividad", onQrActividad, icono = Icons.Default.QrCode2, secundario = true)
                BotonGrande("Asignar voluntarios", onVoluntarios, icono = Icons.Default.GroupAdd, secundario = true)
                BotonGrande("Ver indicadores", onIndicadores, icono = Icons.Default.BarChart, secundario = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onEditar, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Editar") }
                    OutlinedButton(
                        { confirmarEliminar = true }, Modifier.weight(1f).heightIn(min = 48.dp), enabled = !ocupado,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Eliminar") }
                }
            }
            Rol.ALUMNO -> {
                BotonGrande("Asistencia: escanear y pasar lista", onAsistencia, icono = Icons.Default.HowToReg)
                BotonGrande("Mostrar QR para la encuesta", onQrActividad, icono = Icons.Default.QrCode2, secundario = true)
            }
            Rol.ASISTENTE -> SeccionAsistente(vm, sesion, a, onPase, escanearActividad, onEncuesta)
        }
    }

    if (confirmarEliminar) {
        DialogoConfirmar(
            "Eliminar actividad", "Se eliminará “${a.nombre}” para todos los usuarios.", "Eliminar",
            onConfirmar = { confirmarEliminar = false; vm.eliminarActividad(a.id, onEliminada) },
            onCancelar = { confirmarEliminar = false }
        )
    }
}

@Composable
private fun SeccionAsistente(
    vm: SyncPassViewModel,
    sesion: Sesion,
    a: ActividadEntity,
    onPase: () -> Unit,
    escanear: () -> Unit,
    onEncuesta: () -> Unit
) {
    val mias by remember(sesion.codigoParticipante) { vm.misInscripciones(sesion.codigoParticipante) }.collectAsStateWithLifecycle(emptyList())
    val inscripcion = mias.firstOrNull { it.actividadId == a.id && it.estado == "INSCRITO" }
    val ocupado = vm.isLoading
    var tipo by rememberSaveable { mutableStateOf("VECINO") }

    HorizontalDivider()
    if (inscripcion == null) {
        Text("Inscripción", style = MaterialTheme.typography.titleLarge)
        SelectorOpciones("Participo como", TipoParticipante.todos, tipo, TipoParticipante::etiqueta) { tipo = it }
        BotonGrande("Inscribirme", { vm.inscribirse(a, tipo) }, icono = Icons.Default.HowToReg, enabled = !ocupado)
    } else {
        Row { Etiqueta("Inscrito/a", cl.duoc.syncpass.ui.theme.ColoresEstado.ok); Spacer(Modifier.width(8.dp)); IconoSync(inscripcion.isSynced, inscripcion.syncError) }
        BotonGrande("Ver mi pase QR", onPase, icono = Icons.Default.QrCode2)
    }
    HorizontalDivider()
    Text("Encuesta de satisfacción", style = MaterialTheme.typography.titleLarge)
    BotonGrande("Escanear QR de la actividad", escanear, icono = Icons.Default.QrCodeScanner, secundario = true)
    TextButton(onEncuesta, modifier = Modifier.heightIn(min = 48.dp)) { Text("¿No puedes escanear? Responder aquí") }
}

@Composable
fun SyncScreen(vm: SyncPassViewModel) {
    val enLinea by vm.enLinea.collectAsStateWithLifecycle()
    val cola by vm.cola.collectAsStateWithLifecycle(ResumenCola())
    val sincronizando by vm.sincronizando.collectAsStateWithLifecycle()
    val ultima by vm.ultimaSync.collectAsStateWithLifecycle()

    Pagina {
        Titulo("Sincronización", if (enLinea) "Conectado a internet" else "Sin conexión: todo se guarda en el teléfono")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cola de envío (is_synced = false)", style = MaterialTheme.typography.titleMedium)
                Dato("Asistencias", cola.asistencias.toString())
                Dato("Encuestas", cola.encuestas.toString())
                Dato("Inscripciones", cola.inscripciones.toString())
                HorizontalDivider()
                Dato("Total pendiente", cola.total.toString())
                Dato("Rechazados por el servidor", cola.errores.toString())
                Dato("Última sincronización", Formatos.haceCuanto(ultima))
            }
        }
        if (sincronizando) LinearProgressIndicator(Modifier.fillMaxWidth())
        BotonGrande(
            if (sincronizando) "Sincronizando…" else "Sincronizar ahora",
            vm::sincronizarAhora, icono = Icons.Default.Sync, enabled = !sincronizando
        )
        Text("¿Cómo funciona?", style = MaterialTheme.typography.titleMedium)
        Text(
            "1. Cada registro se guarda primero en el teléfono (Room) con is_synced = falso.\n" +
                "2. Al haber señal se envían por lotes al servidor; un registro repetido no se duplica (uuid).\n" +
                "3. Luego se descargan proyectos, actividades y registros de otros teléfonos.\n" +
                "4. Si el mismo dato se editó en dos lugares, gana el de marca de tiempo más reciente.\n" +
                "Esto ocurre solo cada 15 minutos y apenas vuelve la conexión.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun PerfilScreen(vm: SyncPassViewModel, authViewModel: AuthViewModel, sesion: Sesion) {
    val cola by vm.cola.collectAsStateWithLifecycle(ResumenCola())
    var confirmar by remember { mutableStateOf(false) }

    Pagina {
        Titulo("Mi sesión")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Dato("Nombre", sesion.nombre)
                Dato("Correo", sesion.email)
                Dato("Perfil", sesion.rol.etiqueta)
                Dato("Código de participante", sesion.codigoParticipante)
                Dato("Sesión válida hasta", Formatos.fechaHora(sesion.expiraEn))
            }
        }
        Text(sesion.rol.descripcion, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BotonGrande("Cerrar sesión", { confirmar = true }, icono = Icons.AutoMirrored.Filled.Logout, secundario = true)
    }

    if (confirmar) {
        DialogoConfirmar(
            titulo = "Cerrar sesión",
            texto = if (cola.total > 0) "Tienes ${cola.total} registros sin enviar. Si cierras sesión ahora se borrarán del teléfono. Sincroniza antes si puedes."
            else "Se borrarán los datos guardados en este teléfono.",
            confirmar = "Cerrar sesión",
            onConfirmar = { confirmar = false; authViewModel.cerrarSesion() },
            onCancelar = { confirmar = false }
        )
    }
}
