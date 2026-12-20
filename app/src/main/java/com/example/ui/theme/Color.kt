package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Gradientes do cartão de saldo por situação (texto branco: contraste ≥ 5:1 em todos). */
object BalanceGradients {
    val ok = listOf(Color(0xFF0B5BB0), Color(0xFF004587), Color(0xFF002E5C))
    val low = listOf(Color(0xFFB45309), Color(0xFF9A4708), Color(0xFF7A3A06))
    val empty = listOf(Color(0xFFC62828), Color(0xFFA8231B), Color(0xFF8A1C15))
}

// Azul-base da paleta
val BrandBlue = Color(0xFF004587)
val BrandBlueDeep = Color(0xFF002E5C)
val BrandBlueBright = Color(0xFF0B5BB0)

// Esquemas Material 3 gerados a partir do azul-base (material-color-utilities, variante "fidelity")
val LightColors = lightColorScheme(
    primary = Color(0xFF004689),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5E3FF),
    onPrimaryContainer = Color(0xFF001B3C),
    inversePrimary = Color(0xFFA8C8FF),
    secondary = Color(0xFF4F5F7B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9E3F8),
    onSecondaryContainer = Color(0xFF273141),
    tertiary = Color(0xFF7E5700),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEAC),
    onTertiaryContainer = Color(0xFF281900),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF9F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF9F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDFE2EE),
    onSurfaceVariant = Color(0xFF424750),
    surfaceTint = Color(0xFF2C5FA2),
    inverseSurface = Color(0xFF2E3035),
    inverseOnSurface = Color(0xFFF0F0F7),
    outline = Color(0xFF737782),
    outlineVariant = Color(0xFFC2C6D2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF9F9FF),
    surfaceDim = Color(0xFFD9D9E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F9),
    surfaceContainer = Color(0xFFEDEDF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE2E2E8),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFA8C8FF),
    onPrimary = Color(0xFF003061),
    primaryContainer = Color(0xFF004689),
    onPrimaryContainer = Color(0xFFD5E3FF),
    inversePrimary = Color(0xFF2C5FA2),
    secondary = Color(0xFFB7C7E7),
    onSecondary = Color(0xFF20314A),
    secondaryContainer = Color(0xFF374762),
    onSecondaryContainer = Color(0xFFD9E3F8),
    tertiary = Color(0xFFFFBA38),
    onTertiary = Color(0xFF432C00),
    tertiaryContainer = Color(0xFF604100),
    onTertiaryContainer = Color(0xFFFFDEAC),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E8),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E8),
    surfaceVariant = Color(0xFF424750),
    onSurfaceVariant = Color(0xFFC2C6D2),
    surfaceTint = Color(0xFFA8C8FF),
    inverseSurface = Color(0xFFE2E2E8),
    inverseOnSurface = Color(0xFF2E3035),
    outline = Color(0xFF8C919C),
    outlineVariant = Color(0xFF424750),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF37393E),
    surfaceDim = Color(0xFF111318),
    surfaceContainerLowest = Color(0xFF0C0E12),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1E2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
)

/**
 * Cores de significado fixo, fora do esquema Material: almoço (âmbar, "sol"),
 * jantar (anil, "noite") e recarga (verde). Âmbar e azul continuam distinguíveis
 * nos tipos mais comuns de daltonismo (protanopia e deuteranopia).
 */
@Immutable
data class MealColors(
    val lunch: Color,
    val onLunch: Color,
    val lunchContainer: Color,
    val onLunchContainer: Color,
    val dinner: Color,
    val onDinner: Color,
    val dinnerContainer: Color,
    val onDinnerContainer: Color,
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
)

val LightMealColors = MealColors(
    lunch = Color(0xFFE09A00),
    onLunch = Color(0xFF281900),
    lunchContainer = Color(0xFFFFDEAC),
    onLunchContainer = Color(0xFF432C00),
    dinner = Color(0xFF4555B7),
    onDinner = Color(0xFFFFFFFF),
    dinnerContainer = Color(0xFFDEE0FF),
    onDinnerContainer = Color(0xFF0E2288),
    positive = Color(0xFF006E2D),
    positiveContainer = Color(0xFFC5FFC8),
    onPositiveContainer = Color(0xFF003914),
)

val DarkMealColors = MealColors(
    lunch = Color(0xFFFFBA38),
    onLunch = Color(0xFF281900),
    lunchContainer = Color(0xFF604100),
    onLunchContainer = Color(0xFFFFDEAC),
    dinner = Color(0xFFBBC3FF),
    onDinner = Color(0xFF0E2288),
    dinnerContainer = Color(0xFF2C3C9E),
    onDinnerContainer = Color(0xFFDEE0FF),
    positive = Color(0xFF62DF7D),
    positiveContainer = Color(0xFF005320),
    onPositiveContainer = Color(0xFFC5FFC8),
)
