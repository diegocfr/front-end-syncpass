package cl.duoc.syncpass.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Claro = lightColorScheme(
    primary = Color(0xFF0B5CAD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5E3FF),
    onPrimaryContainer = Color(0xFF001B3C),
    secondary = Color(0xFF00696B),
    secondaryContainer = Color(0xFFB2F0EF),
    tertiary = Color(0xFF8A5100),
    tertiaryContainer = Color(0xFFFFDDB8),
    error = Color(0xFFB3261E),
    background = Color(0xFFF8F9FF),
    surface = Color(0xFFF8F9FF)
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFA7C8FF),
    onPrimary = Color(0xFF003061),
    primaryContainer = Color(0xFF004788),
    onPrimaryContainer = Color(0xFFD5E3FF),
    secondary = Color(0xFF80D5D4),
    secondaryContainer = Color(0xFF004F51),
    tertiary = Color(0xFFFFB960),
    tertiaryContainer = Color(0xFF693C00),
    background = Color(0xFF111318),
    surface = Color(0xFF111318)
)

private val base = Typography()
private val Tipografia = base.copy(
    bodyLarge = base.bodyLarge.copy(fontSize = 17.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 15.sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold)
)

@Composable
fun SyncPassTheme(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Oscuro else Claro,
        typography = Tipografia,
        content = contenido
    )
}

object ColoresEstado {
    val ok = Color(0xFF2E7D32)
    val alerta = Color(0xFFB26A00)
    val error = Color(0xFFC62828)
}
