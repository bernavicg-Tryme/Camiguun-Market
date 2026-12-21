package ph.camiguin.market.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Teal = Color(0xFF00796B)
private val TealSoft = Color(0xFFB2DFDB)
private val TealDark = Color(0xFF00251F)
private val Mango = Color(0xFFF57C00)

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = TealSoft,
    onPrimaryContainer = TealDark,
    secondary = Mango,
    onSecondary = Color.White,
    background = Color(0xFFF7FAF9),
    surface = Color.White
)

@Composable
fun CamiguinMarketTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}
