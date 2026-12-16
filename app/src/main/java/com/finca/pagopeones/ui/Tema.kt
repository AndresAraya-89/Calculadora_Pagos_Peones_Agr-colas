package com.finca.pagopeones.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Paleta de la app: verde y blanco, los colores del logo (alto contraste, legible al sol).
val Verde = Color(0xFF17633A)
val VerdeOscuro = Color(0xFF0D3F24)
val VerdeLogo = Color(0xFF8FD19E)
val VerdeClaro = Color(0xFFEAF6EE)
val VerdeBorde = Color(0xFFCBE6D3)
val Tinta = Color(0xFF12301F)
val TintaSuave = Color(0xFF41604D)
val Blanco = Color(0xFFFFFFFF)
val Rojo = Color(0xFFB3261E)
val Ambar = Color(0xFF8A5A00)
val AmbarClaro = Color(0xFFFFF4DC)

private val esquema = lightColorScheme(
    primary = Verde,
    onPrimary = Blanco,
    primaryContainer = VerdeClaro,
    onPrimaryContainer = VerdeOscuro,
    secondary = Verde,
    onSecondary = Blanco,
    secondaryContainer = VerdeClaro,
    onSecondaryContainer = VerdeOscuro,
    background = Blanco,
    onBackground = Tinta,
    surface = Blanco,
    onSurface = Tinta,
    surfaceVariant = VerdeClaro,
    onSurfaceVariant = TintaSuave,
    surfaceContainer = Blanco,
    surfaceContainerHigh = Blanco,
    surfaceContainerHighest = VerdeClaro,
    outline = VerdeBorde,
    outlineVariant = VerdeBorde,
    error = Rojo,
)

@Composable
fun TemaPlanilla(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = content)
}
