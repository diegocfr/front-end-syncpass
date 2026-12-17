package cl.duoc.syncpass.ui.components

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.syncpass.data.local.ActividadEntity
import cl.duoc.syncpass.data.model.EstadoValidacion
import cl.duoc.syncpass.ui.theme.ColoresEstado
import cl.duoc.syncpass.util.Formatos
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@Composable
fun Pagina(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = contenido
    )
}

@Composable
fun BotonGrande(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    enabled: Boolean = true,
    secundario: Boolean = false
) {
    val contenido: @Composable RowScope.() -> Unit = {
        if (icono != null) {
            Icon(icono, contentDescription = null)
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
    val mod = modifier.fillMaxWidth().heightIn(min = 56.dp)
    if (secundario) OutlinedButton(onClick, mod, enabled, content = contenido)
    else Button(onClick, mod, enabled, content = contenido)
}

@Composable
fun Titulo(texto: String, subtitulo: String? = null) {
    Column {
        Text(texto, style = MaterialTheme.typography.headlineSmall)
        if (subtitulo != null) {
            Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BannerConexion(enLinea: Boolean, pendientes: Int, sincronizando: Boolean) {
    val (fondo, icono, texto) = when {
        sincronizando -> Triple(MaterialTheme.colorScheme.primaryContainer, Icons.Default.Sync, "Sincronizando…")
        !enLinea -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer, Icons.Default.CloudOff,
            if (pendientes > 0) "Sin conexión · $pendientes por enviar" else "Sin conexión · trabajando offline"
        )
        pendientes > 0 -> Triple(MaterialTheme.colorScheme.tertiaryContainer, Icons.Default.CloudUpload, "$pendientes registros por enviar")
        else -> Triple(MaterialTheme.colorScheme.secondaryContainer, Icons.Default.CloudDone, "En línea · todo sincronizado")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(fondo)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .semantics { contentDescription = texto },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Etiqueta(texto: String, color: Color) {
    Text(
        texto,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

@Composable
fun EtiquetaValidacion(estado: String) {
    val color = when (estado) {
        EstadoValidacion.VALIDA -> ColoresEstado.ok
        EstadoValidacion.FUERA_DE_RADIO -> ColoresEstado.error
        else -> ColoresEstado.alerta
    }
    Etiqueta(EstadoValidacion.etiqueta(estado), color)
}

@Composable
fun IconoSync(sincronizado: Boolean, error: String?) {
    when {
        error != null -> Icon(Icons.Default.ErrorOutline, "Rechazado: $error", tint = ColoresEstado.error)
        sincronizado -> Icon(Icons.Default.CloudDone, "Sincronizado", tint = ColoresEstado.ok)
        else -> Icon(Icons.Default.CloudQueue, "Pendiente de envío", tint = ColoresEstado.alerta)
    }
}

@Composable
fun TarjetaActividad(actividad: ActividadEntity, nombreProyecto: String?, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (nombreProyecto != null) {
                Text(nombreProyecto.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(actividad.nombre, style = MaterialTheme.typography.titleLarge)
            Fila(Icons.Default.Event, Formatos.fechaHora(actividad.fechaHora))
            Fila(Icons.Default.Place, actividad.lugar)
            Fila(Icons.Default.Groups, "${actividad.cupos} cupos")
        }
    }
}

@Composable
fun Fila(icono: ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun Dato(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(etiqueta, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
    }
}

@Composable
fun SelectorOpciones(titulo: String, opciones: List<String>, seleccion: String, etiqueta: (String) -> String = { it }, onSeleccion: (String) -> Unit) {
    Column {
        Text(titulo, style = MaterialTheme.typography.titleSmall)
        opciones.forEach { op ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = seleccion == op,
                    onClick = { onSeleccion(op) },
                    modifier = Modifier.semantics { contentDescription = etiqueta(op) }
                )
                Text(etiqueta(op))
            }
        }
    }
}

@Composable
fun MensajeVacio(texto: String) {
    Text(
        texto,
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun AccesoDenegado(onVolver: () -> Unit) {
    Pagina {
        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(64.dp).align(Alignment.CenterHorizontally))
        Text("Acceso no autorizado", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text("Tu perfil no tiene permiso para ver esta pantalla.", modifier = Modifier.align(Alignment.CenterHorizontally))
        BotonGrande("Volver al inicio", onVolver)
    }
}

@Composable
fun DialogoConfirmar(titulo: String, texto: String, confirmar: String, onConfirmar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(confirmar) } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

fun generarQr(texto: String, lado: Int = 600): ImageBitmap {
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, lado, lado, mapOf(EncodeHintType.MARGIN to 1))
    val pixeles = IntArray(lado * lado) { i ->
        if (matriz.get(i % lado, i / lado)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    return Bitmap.createBitmap(pixeles, lado, lado, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
fun QrImagen(texto: String, descripcion: String, tamano: Dp = 280.dp) {
    val imagen = remember(texto) { generarQr(texto) }
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(12.dp)
    ) {
        Image(imagen, contentDescription = descripcion, modifier = Modifier.size(tamano), filterQuality = FilterQuality.None)
    }
}

@Composable
fun rememberEscanerQr(mensaje: String, onLeido: (String?) -> Unit): () -> Unit {
    val accion by rememberUpdatedState(onLeido)
    val lanzador = rememberLauncherForActivityResult(ScanContract()) { resultado -> accion(resultado.contents) }
    return {
        lanzador.launch(
            ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(mensaje)
                .setBeepEnabled(true)
                .setOrientationLocked(false)
        )
    }
}

@Composable
fun PedirPermisoUbicacion() {
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    LaunchedEffect(Unit) {
        lanzador.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}
