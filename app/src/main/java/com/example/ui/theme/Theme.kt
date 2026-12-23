package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudyTimeLightColorScheme = lightColorScheme(
    primary = BotanicalEmerald,
    onPrimary = Color.White,
    primaryContainer = MintDew,
    onPrimaryContainer = DeepForestGreen,
    secondary = LiquidPink,
    onSecondary = Color.White,
    secondaryContainer = PastelBlushPink,
    onSecondaryContainer = Color(0xFF6B1D45),
    tertiary = TimerRoyalBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = TimerDeepCobalt,
    background = SoftSageMist,
    onBackground = InkForest,
    surface = WarmIvoryCream,
    onSurface = InkForest,
    surfaceVariant = Color(0xFFE7F0EB),
    onSurfaceVariant = MutedSlate,
    error = CoralAlert,
    onError = Color.White,
    outline = Color(0xFFB8CCC1)
)

val StudyTimeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun StudyTimeTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudyTimeLightColorScheme,
        typography = studyTimeTypography(isArabic = isArabic),
        shapes = StudyTimeShapes,
        content = content
    )
}
