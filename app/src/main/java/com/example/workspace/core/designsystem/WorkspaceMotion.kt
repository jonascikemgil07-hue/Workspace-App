package com.example.workspace.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * App-weite Bewegungspräferenz. Wird an der Wurzel aus den Einstellungen gesetzt, damit jede
 * Komponente Animationen respektvoll abschalten kann, ohne die Einstellung durchreichen zu müssen.
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

object WorkspaceMotion {
    const val Quick = 120
    const val Standard = 200
    const val Deliberate = 280

    val EaseOut = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

/**
 * Ruhiges "gedrückt"-Feedback: die Fläche schrumpft minimal beim Antippen und federt sanft zurück.
 * Respektiert [LocalReduceMotion]. Der übergebene [interactionSource] muss derselbe sein, der am
 * klickbaren Element hängt (z. B. `Surface(onClick = …, interactionSource = …)`).
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.985f,
): Modifier {
    if (LocalReduceMotion.current) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(
            durationMillis = WorkspaceMotion.Quick,
            easing = WorkspaceMotion.EaseOut,
        ),
        label = "pressScale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Ein einmaliger, kurzer Screen- oder Zustandsauftritt. Nur Alpha und Translation werden animiert,
 * damit auch komplexere Inhalte ohne Layout-Neuberechnung ruhig erscheinen.
 */
@Composable
fun Modifier.workspaceEntrance(
    distancePx: Float = 18f,
): Modifier {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { visible = true }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            tween(WorkspaceMotion.Deliberate, easing = WorkspaceMotion.EaseOut)
        },
        label = "workspaceEntrance",
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * distancePx
    }
}
