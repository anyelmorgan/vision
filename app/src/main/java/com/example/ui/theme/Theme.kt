package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OptiVisionColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = Color.White,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = OpticalBlue,
    onSecondary = Color.White,
    secondaryContainer = OpticalBlueContainer,
    onSecondaryContainer = OnOpticalBlueContainer,
    tertiary = ProfitGreen,
    onTertiary = Color.White,
    tertiaryContainer = ProfitGreenContainer,
    onTertiaryContainer = OnProfitGreenContainer,
    background = LightBackground,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondary,
    outline = OutlineSubtle,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = OnAlertRedContainer,
)

val OptiVisionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
)

@Composable
fun OptiVisionTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = OptiVisionColorScheme,
        typography = Typography,
        shapes = OptiVisionShapes,
        content = content,
    )
}
