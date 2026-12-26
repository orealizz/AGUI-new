package su.funtime.agui.surface.node

import su.funtime.agui.configuration.gui.GUIConfigFile
import su.funtime.agui.surface.animation.*

internal class NodeRegistry {
    var config: GUIConfigFile? = null
    val templateBlocks = mutableMapOf<String, NodeBuilder.() -> Unit>()
    val definitions = linkedMapOf<Int, GUINode>()
    val active = mutableMapOf<Int, NodeBuilder>()
    val animations = mutableMapOf<Int, GUIAnimation<*>>()
    val tasks = mutableMapOf<Int, AnimationManager.Job>()
    val updates = mutableMapOf<Int, AnimationManager.Job>()
    val snapshot = su.funtime.agui.surface.render.RenderSnapshot()
    val editable = mutableSetOf<Int>()
    fun stop(slot: Int) {
        active.remove(slot)
        animations.remove(slot)?.changed = {}
        tasks.remove(slot)?.cancel()
        updates.remove(slot)?.cancel()
    }
    fun reset() {
        animations.values.forEach { it.changed = {} }
        tasks.values.forEach { it.cancel() }
        updates.values.forEach { it.cancel() }
        tasks.clear()
        updates.clear()
        animations.clear()
        active.clear()
        config = null
        templateBlocks.clear()
        definitions.clear()
        editable.clear()
    }
}
