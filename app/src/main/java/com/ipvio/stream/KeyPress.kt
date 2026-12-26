package com.ipvio.stream

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch

/**
 * T-394: what a finger sees while it presses an element on phone and tablet. The focus of the TV has no meaning there, so the pressed element
 * takes the focus colour behind its content; a light film on top shows the press on pictures, which hide that colour. Every `clickable` of
 * the app gets it (`App()` provides it as the indication), so no element needs its own pressed state. No motion, only two rectangles while pressed.
 * TV keeps the indication of the system.
 */
object KeyPress : IndicationNodeFactory {
    /** The accent of a main button stays visible under it, and its dark text readable. */
    private const val FILL = 0.6f

    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = System.identityHashCode(this)

    private class PressNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
        private var presses = 0

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect {
                    val before = presses
                    when (it) {
                        is PressInteraction.Press -> presses++
                        is PressInteraction.Release, is PressInteraction.Cancel -> presses = (presses - 1).coerceAtLeast(0)
                    }
                    if ((before > 0) != (presses > 0)) invalidateDraw()
                }
            }
        }

        override fun onDetach() { presses = 0 }

        override fun ContentDrawScope.draw() {
            if (presses > 0) drawRect(DeepAccent, alpha = FILL)
            drawContent()
            if (presses > 0) drawRect(DS.Overlay1)
        }
    }
}
