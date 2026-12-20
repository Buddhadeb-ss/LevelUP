package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AccentPreset(
    val key: String,
    val label: String,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color
) {
    EMERALD("emerald", "Emerald", EmeraldPrimary, EmeraldDim, Color(0xFF04261B)),
    CYAN("cyan", "Cyan", CyanAccent, CyanDim, Color(0xFF03232A)),
    AMBER("amber", "Amber", AmberPending, AmberDim, Color(0xFF281902)),
    INDIGO("indigo", "Indigo", IndigoAccent, IndigoDim, Color(0xFF141538));

    companion object {
        fun fromKey(key: String): AccentPreset = entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

@Immutable
data class BaseLayerColors(
    val cardBorder: Color = SlateBorder,
    val cardBorderStrong: Color = SlateBorderStrong,
    val surfaceElevated: Color = SlateSurfaceElevated,
    val emerald: Color = EmeraldPrimary,
    val emeraldDim: Color = EmeraldDim,
    val amber: Color = AmberPending,
    val amberDim: Color = AmberDim,
    val amberBorder: Color = AmberBorder,
    val rose: Color = RoseUrgent,
    val roseDim: Color = RoseDim,
    val roseBorder: Color = RoseBorder,
    val examPauseBg: Color = ExamPauseBg,
    val examPauseBorder: Color = ExamPauseBorder,
    val textSecondary: Color = SecondarySlateText,
    val textMuted: Color = MutedSlateText
)

val LocalBaseLayerColors = staticCompositionLocalOf { BaseLayerColors() }

val BaseLayerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BaseLayerTheme(
    accentPreset: AccentPreset = AccentPreset.EMERALD,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentPreset.primary,
        onPrimary = accentPreset.onPrimary,
        primaryContainer = accentPreset.primaryContainer,
        onPrimaryContainer = OffWhiteText,
        secondary = EmeraldPrimary,
        onSecondary = OnAccentDark,
        secondaryContainer = EmeraldDim,
        onSecondaryContainer = OffWhiteText,
        tertiary = AmberPending,
        onTertiary = Color(0xFF261800),
        tertiaryContainer = AmberDim,
        onTertiaryContainer = OffWhiteText,
        error = RoseUrgent,
        onError = Color.White,
        errorContainer = RoseDim,
        onErrorContainer = RoseUrgent,
        background = CharcoalBackground,
        onBackground = OffWhiteText,
        surface = CharcoalBackground,
        onSurface = OffWhiteText,
        surfaceVariant = SlateSurface,
        onSurfaceVariant = SecondarySlateText,
        surfaceContainerLowest = CharcoalBackground,
        surfaceContainerLow = SlateSurface,
        surfaceContainer = SlateSurface,
        surfaceContainerHigh = SlateSurfaceElevated,
        surfaceContainerHighest = SlateSurfaceHigh,
        outline = SlateBorderStrong,
        outlineVariant = SlateBorder
    )

    androidx.compose.runtime.CompositionLocalProvider(
        LocalBaseLayerColors provides BaseLayerColors()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BaseLayerTypography,
            shapes = BaseLayerShapes,
            content = content
        )
    }
}
