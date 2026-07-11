package com.example.workspace.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceDarkPalette
import com.example.workspace.core.designsystem.WorkspaceLightPalette

private val WorkspaceLightColors = lightColorScheme(
    background = WorkspaceLightPalette.background,
    surface = WorkspaceLightPalette.surface,
    surfaceVariant = WorkspaceLightPalette.surfaceMuted,
    primary = WorkspaceLightPalette.textPrimary,
    onPrimary = WorkspaceLightPalette.surface,
    onBackground = WorkspaceLightPalette.textPrimary,
    onSurface = WorkspaceLightPalette.textPrimary,
    outline = WorkspaceLightPalette.border,
    error = WorkspaceLightPalette.destructive,
)

private val WorkspaceDarkColors = darkColorScheme(
    background = WorkspaceDarkPalette.background,
    surface = WorkspaceDarkPalette.surface,
    surfaceVariant = WorkspaceDarkPalette.surfaceMuted,
    primary = WorkspaceDarkPalette.textPrimary,
    onPrimary = WorkspaceDarkPalette.background,
    onBackground = WorkspaceDarkPalette.textPrimary,
    onSurface = WorkspaceDarkPalette.textPrimary,
    outline = WorkspaceDarkPalette.border,
    error = WorkspaceDarkPalette.destructive,
)

private val WorkspaceTypography = Typography(
    displayLarge = Typography().displayLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    headlineLarge = Typography().headlineLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
    ),
    titleLarge = Typography().titleLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    titleMedium = Typography().titleMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = Typography().bodyLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = Typography().bodyMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = Typography().labelLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun WorkspaceTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val targetPalette = if (darkTheme) WorkspaceDarkPalette else WorkspaceLightPalette
    if (WorkspaceColors.palette != targetPalette) {
        WorkspaceColors.palette = targetPalette
    }
    MaterialTheme(
        colorScheme = if (darkTheme) WorkspaceDarkColors else WorkspaceLightColors,
        typography = WorkspaceTypography,
        content = content,
    )
}
