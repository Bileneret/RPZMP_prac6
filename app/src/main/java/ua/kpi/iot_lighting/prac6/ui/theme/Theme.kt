package ua.kpi.iot_lighting.prac6.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import ua.kpi.iot_lighting.prac6.domain.model.ThemeMode

/**
 * Набір кольорів застосунку (ПЗ26).
 *
 * Раніше це були константи однієї темної схеми. Тепер вони зібрані
 * в палітру, а екрани беруть їх через CompositionLocal, тому світла
 * і темна теми працюють без дублювання розмітки.
 */
@Immutable
data class AppPalette(
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val amber: Color,
    val amberContainer: Color,
    val azure: Color,
    val azureContainer: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val crimson: Color,
    val crimsonContainer: Color,
    val slateMuted: Color,
    val onAccent: Color,
)

val DarkPalette = AppPalette(
    canvas = DarkCanvas,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    outline = DarkOutline,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    amber = DarkAmber,
    amberContainer = DarkAmberContainer,
    azure = DarkAzure,
    azureContainer = DarkAzureContainer,
    emerald = DarkEmerald,
    emeraldContainer = DarkEmeraldContainer,
    crimson = DarkCrimson,
    crimsonContainer = DarkCrimsonContainer,
    slateMuted = DarkSlateMuted,
    onAccent = DarkCanvas,
)

val LightPalette = AppPalette(
    canvas = LightCanvas,
    surface = LightSurface,
    surfaceElevated = LightSurfaceElevated,
    outline = LightOutline,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    amber = LightAmber,
    amberContainer = LightAmberContainer,
    azure = LightAzure,
    azureContainer = LightAzureContainer,
    emerald = LightEmerald,
    emeraldContainer = LightEmeraldContainer,
    crimson = LightCrimson,
    crimsonContainer = LightCrimsonContainer,
    slateMuted = LightSlateMuted,
    onAccent = Color.White,
)

val LocalAppPalette = staticCompositionLocalOf { DarkPalette }

// Імена збережені з попередніх робіт, щоб не переписувати кожен екран.
// Геттери читають палітру з CompositionLocal, тому колір завжди актуальний.
val CanvasBase: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.canvas

val SurfaceCard: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surface

val SurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.surfaceElevated

val OutlineSubtle: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.outline

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.textPrimary

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.textSecondary

val AmberPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.amber

val AmberContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.amberContainer

val AzureAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.azure

val AzureContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.azureContainer

val EmeraldSuccess: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.emerald

val EmeraldContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.emeraldContainer

val CrimsonError: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.crimson

val CrimsonContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.crimsonContainer

val SlateMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAppPalette.current.slateMuted

private fun AppPalette.toColorScheme(dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = amber,
        onPrimary = onAccent,
        primaryContainer = amberContainer,
        onPrimaryContainer = textPrimary,
        secondary = azure,
        onSecondary = onAccent,
        secondaryContainer = azureContainer,
        onSecondaryContainer = textPrimary,
        tertiary = emerald,
        onTertiary = onAccent,
        tertiaryContainer = emeraldContainer,
        onTertiaryContainer = textPrimary,
        background = canvas,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = textSecondary,
        outline = outline,
        error = crimson,
        onError = onAccent,
        errorContainer = crimsonContainer,
        onErrorContainer = textPrimary,
    )
} else {
    lightColorScheme(
        primary = amber,
        onPrimary = onAccent,
        primaryContainer = amberContainer,
        onPrimaryContainer = textPrimary,
        secondary = azure,
        onSecondary = onAccent,
        secondaryContainer = azureContainer,
        onSecondaryContainer = textPrimary,
        tertiary = emerald,
        onTertiary = onAccent,
        tertiaryContainer = emeraldContainer,
        onTertiaryContainer = textPrimary,
        background = canvas,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = textSecondary,
        outline = outline,
        error = crimson,
        onError = onAccent,
        errorContainer = crimsonContainer,
        onErrorContainer = textPrimary,
    )
}

@Composable
fun IoTLightingTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (dark) DarkPalette else LightPalette

    SyncSystemBars(dark = dark)

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(dark),
            typography = AppTypography,
            content = content,
        )
    }
}

/** Іконки статус-бару мають бути темними на світлій темі й навпаки. */
@Composable
private fun SyncSystemBars(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val activity = view.context.findActivity() ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
