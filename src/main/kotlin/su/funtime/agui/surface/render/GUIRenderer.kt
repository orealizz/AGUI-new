package su.funtime.agui.surface.render

import su.funtime.agui.surface.node.NodeBuilder
import su.funtime.agui.surface.animation.impl.FrameAnimation

internal class GUIRenderer(private val context: RenderContext) {
    fun refresh(slot: Int): Unit = with(context) {
        val definition = nodes.definitions[slot] ?: return
        val builder = NodeBuilder(surface, slot)
        definition.configure(builder)
        nodes.stop(slot)
        if (builder.period > 0) nodes.updates[slot] = surface.manager.scheduler.Job(surface, builder.period) { surface.refresh(slot) }
        if (!builder.visible(builder)) return write(slot, null)
        nodes.active[slot] = builder
        val item = builder.build()
        val animation = FrameAnimation.prepare(builder, item)
        if (animation == null) write(slot, item)
        else {
            var started = false
            surface.animate(slot, animation) { started = true; write(slot, it) }
            if (!started) write(slot, item)
        }
    }
}
