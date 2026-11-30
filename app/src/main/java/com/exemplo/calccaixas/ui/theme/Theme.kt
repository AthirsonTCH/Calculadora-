package com.exemplo.calccaixas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF4F5BD5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1E4FF),
    onPrimaryContainer = Color(0xFF151C6B),
    secondaryContainer = Color(0xFFE7E8F4),
    onSecondaryContainer = Color(0xFF2C3060),
    tertiary = Color(0xFF00897B),
    tertiaryContainer = Color(0xFFCDEFEA),
    onTertiaryContainer = Color(0xFF00382F),
    errorContainer = Color(0xFFFFE1DE),
    onErrorContainer = Color(0xFF8C1D18),
    background = Color(0xFFF7F7FB),
    surface = Color(0xFFF7F7FB),
    surfaceVariant = Color(0xFFECECF3),
    onSurfaceVariant = Color(0xFF5B5D6E),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    outline = Color(0xFFC6C7D4),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9AA4FF),
    onPrimary = Color(0xFF111766),
    primaryContainer = Color(0xFF2D3591),
    onPrimaryContainer = Color(0xFFE1E4FF),
    secondaryContainer = Color(0xFF2A2C3D),
    onSecondaryContainer = Color(0xFFD5D7F2),
    tertiary = Color(0xFF5FD4C2),
    tertiaryContainer = Color(0xFF0F4A42),
    onTertiaryContainer = Color(0xFFBFF1E8),
    errorContainer = Color(0xFF5C1C19),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111217),
    surface = Color(0xFF111217),
    surfaceVariant = Color(0xFF232530),
    onSurfaceVariant = Color(0xFFA9ABBD),
    surfaceContainerHigh = Color(0xFF1C1D25),
    outline = Color(0xFF41434F),
)

@Composable
fun CalcTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content,
    )
}
