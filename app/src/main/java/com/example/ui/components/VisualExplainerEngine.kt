package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.model.VisualSpec
import com.example.ui.visuals.VisualExplainerPlayer

/**
 * Public facade for the Remotion/Manim-inspired Cinema Mini-Video Explainer Engine.
 * Delegates to the modular implementation under `com.example.ui.visuals`.
 */
@Composable
fun VisualExplainerCard(
    spec: VisualSpec,
    isFatigueMode: Boolean,
    modifier: Modifier = Modifier
) {
    VisualExplainerPlayer(
        spec = spec,
        isFatigueMode = isFatigueMode,
        modifier = modifier
    )
}
