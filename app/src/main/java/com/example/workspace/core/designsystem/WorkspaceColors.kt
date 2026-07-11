package com.example.workspace.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class WorkspacePalette(
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfacePressed: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val destructive: Color,
    val accent: Color,
)

val WorkspaceLightPalette = WorkspacePalette(
    background = Color(0xFFFAF9F7),
    surface = Color(0xFFFFFEFC),
    surfaceMuted = Color(0xFFF2F0ED),
    surfacePressed = Color(0xFFE9E6E2),
    border = Color(0xFFE7E3DE),
    divider = Color(0xFFEDEAE6),
    textPrimary = Color(0xFF2B2A28),
    textSecondary = Color(0xFF7D7973),
    textTertiary = Color(0xFFA7A29B),
    destructive = Color(0xFFE35D52),
    accent = Color(0xFF2F80D8),
)

val WorkspaceDarkPalette = WorkspacePalette(
    background = Color(0xFF171614),
    surface = Color(0xFF201F1C),
    surfaceMuted = Color(0xFF292721),
    surfacePressed = Color(0xFF333029),
    border = Color(0xFF39362F),
    divider = Color(0xFF2E2B26),
    textPrimary = Color(0xFFEDE8E0),
    textSecondary = Color(0xFFB2ABA0),
    textTertiary = Color(0xFF7F786D),
    destructive = Color(0xFFFF8177),
    accent = Color(0xFF89BDF7),
)

object WorkspaceColors {
    // Snapshot-backed so that every composable reading WorkspaceColors.* recomposes
    // when the palette changes (e.g. live light/dark switch in settings).
    internal var palette: WorkspacePalette by mutableStateOf(WorkspaceLightPalette)

    val Background get() = palette.background
    val Surface get() = palette.surface
    val SurfaceMuted get() = palette.surfaceMuted
    val SurfacePressed get() = palette.surfacePressed
    val Border get() = palette.border
    val Divider get() = palette.divider
    val TextPrimary get() = palette.textPrimary
    val TextSecondary get() = palette.textSecondary
    val TextTertiary get() = palette.textTertiary
    val Destructive get() = palette.destructive
    val Accent get() = palette.accent
}
