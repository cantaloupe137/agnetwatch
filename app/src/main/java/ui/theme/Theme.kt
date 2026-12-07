package com.agentwatch.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

val RiskRed = Color(0xFFC62828)
val RiskAmber = Color(0xFFB26A00)
val RiskGreen = Color(0xFF2E7D32)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D47A1),
    onPrimary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    error = RiskRed
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF002B55),
    error = Color(0xFFFF8A80)
)

private fun TextStyle.scaled(s: Float) =
    copy(fontSize = fontSize * s, lineHeight = lineHeight * s)

private fun elderTypography(base: Typography, s: Float) = base.copy(
    headlineMedium = base.headlineMedium.scaled(s),
    headlineSmall = base.headlineSmall.scaled(s),
    titleLarge = base.titleLarge.scaled(s),
    titleMedium = base.titleMedium.scaled(s),
    bodyLarge = base.bodyLarge.scaled(s),
    bodyMedium = base.bodyMedium.scaled(s),
    bodySmall = base.bodySmall.scaled(s),
    labelLarge = base.labelLarge.scaled(s),
    labelMedium = base.labelMedium.scaled(s)
)

@Composable
fun AgentWatchTheme(elderMode: Boolean, content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    val typography = if (elderMode) elderTypography(Typography(), 1.3f) else Typography()
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

fun riskColor(level: com.agentwatch.app.domain.model.RiskLevel): Color = when (level) {
    com.agentwatch.app.domain.model.RiskLevel.HIGH -> RiskRed
    com.agentwatch.app.domain.model.RiskLevel.CAUTION -> RiskAmber
    com.agentwatch.app.domain.model.RiskLevel.NORMAL -> RiskGreen
}
