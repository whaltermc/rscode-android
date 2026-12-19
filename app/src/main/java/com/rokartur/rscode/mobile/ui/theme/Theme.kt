package com.rokartur.rscode.mobile.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val BrandOrange = Color(0xFFF3632F)
val BrandInk = Color(0xFF1F1714)

/**
 * VS Code Dark+ inspired colors. The same roles map to the VS Code chrome:
 * editor = surfaceContainerLowest, sidebar = surfaceContainerLow,
 * activity bar = secondaryContainer, title bar = surfaceContainerHighest,
 * tabs bar = surfaceContainerLow, status bar = primary.
 */
private val VsCodeDarkColors = darkColorScheme(
    primary = Color(0xFF007ACC),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF094771),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF007ACC),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF4EC9B0),
    onTertiary = Color(0xFF06231D),
    tertiaryContainer = Color(0xFF37373D),
    onTertiaryContainer = Color(0xFFCCCCCC),
    error = Color(0xFFF14C4C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF5A1D1D),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1E1E1E),
    onBackground = Color(0xFFCCCCCC),
    surface = Color(0xFF252526),
    onSurface = Color(0xFFCCCCCC),
    surfaceVariant = Color(0xFF2D2D30),
    onSurfaceVariant = Color(0xFF9D9D9D),
    outline = Color(0xFF6E6E6E),
    outlineVariant = Color(0xFF3C3C3C),
    inverseSurface = Color(0xFFCCCCCC),
    inverseOnSurface = Color(0xFF252526),
    inversePrimary = Color(0xFF007ACC),
    surfaceDim = Color(0xFF1E1E1E),
    surfaceBright = Color(0xFF3C3C3C),
    surfaceContainerLowest = Color(0xFF1E1E1E),
    surfaceContainerLow = Color(0xFF252526),
    surfaceContainer = Color(0xFF2D2D30),
    surfaceContainerHigh = Color(0xFF333333),
    surfaceContainerHighest = Color(0xFF3C3C3C)
)

/** VS Code Light+ inspired colors. The status bar and activity bar stay dark, as in VS Code. */
private val VsCodeLightColors = lightColorScheme(
    primary = Color(0xFF005FB8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCE4F7),
    onPrimaryContainer = Color(0xFF001A2E),
    secondary = Color(0xFF005FB8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2C2C2C),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFF007ACC),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E8E8),
    onTertiaryContainer = Color(0xFF333333),
    error = Color(0xFFE51400),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE0DB),
    onErrorContainer = Color(0xFF5A0B00),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF333333),
    surface = Color(0xFFF3F3F3),
    onSurface = Color(0xFF333333),
    surfaceVariant = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF616161),
    outline = Color(0xFFB8B8B8),
    outlineVariant = Color(0xFFE5E5E5),
    inverseSurface = Color(0xFF333333),
    inverseOnSurface = Color(0xFFF3F3F3),
    inversePrimary = Color(0xFF4DA8E8),
    surfaceDim = Color(0xFFF3F3F3),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F3F3),
    surfaceContainer = Color(0xFFECECEC),
    surfaceContainerHigh = Color(0xFFE0E0E0),
    surfaceContainerHighest = Color(0xFFDDDDDD)
)

private val BaseTypography = Typography()

private val VsCodeTypography = BaseTypography.copy(
    headlineMedium = BaseTypography.headlineMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = BaseTypography.headlineSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = BaseTypography.titleLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = BaseTypography.titleMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    titleSmall = BaseTypography.titleSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = BaseTypography.bodyLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = BaseTypography.bodyMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = BaseTypography.bodySmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = BaseTypography.labelLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = BaseTypography.labelMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = BaseTypography.labelSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp
    )
)

/** VS Code uses square corners. Material shapes are kept small for touch targets only. */
private val VsCodeShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun RscodeTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    content: @Composable () -> Unit
) {
    // VS Code palette only. Material You dynamic colors are ignored on purpose.
    val colorScheme = if (darkTheme) VsCodeDarkColors else VsCodeLightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VsCodeTypography,
        shapes = VsCodeShapes,
        content = content
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
