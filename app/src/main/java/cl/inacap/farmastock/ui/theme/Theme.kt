package cl.inacap.farmastock.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Paleta: blanco + celeste. El primario es un celeste profundo para que el texto blanco se lea bien.
val Celeste = Color(0xFF0277BD)
val CelesteClaro = Color(0xFFD6F0FF)
val CelesteVivo = Color(0xFF4FC3F7)
val Aviso = Color(0xFFB26A00)
val AvisoClaro = Color(0xFFFFE9C7)
val Exito = Color(0xFF2E7D32)

private val FarmaColors = lightColorScheme(
    primary = Celeste,
    onPrimary = Color.White,
    primaryContainer = CelesteClaro,
    onPrimaryContainer = Color(0xFF01344F),
    secondary = CelesteVivo,
    onSecondary = Color(0xFF00273A),
    secondaryContainer = Color(0xFFE3F4FC),
    onSecondaryContainer = Color(0xFF01344F),
    tertiary = Aviso,
    onTertiary = Color.White,
    tertiaryContainer = AvisoClaro,
    onTertiaryContainer = Color(0xFF3B2300),
    background = Color.White,
    onBackground = Color(0xFF0F1D26),
    surface = Color.White,
    onSurface = Color(0xFF0F1D26),
    surfaceVariant = Color(0xFFEAF5FB),
    onSurfaceVariant = Color(0xFF4A5B66),
    surfaceTint = Celeste,
    outline = Color(0xFF8AA0AD),
    outlineVariant = Color(0xFFC9DDE8),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFDE7E7),
    onErrorContainer = Color(0xFF5C0A0A),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3FAFE),
    surfaceContainer = Color(0xFFEAF5FB),
    surfaceContainerHigh = Color(0xFFE1F0F8),
    surfaceContainerHighest = Color(0xFFD8EBF5)
)

private val FarmaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

/** Tema único y claro (blanco con celeste): se ve igual sin importar el modo oscuro del teléfono. */
@Composable
fun FarmaStockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = FarmaColors, shapes = FarmaShapes, content = content)
}
