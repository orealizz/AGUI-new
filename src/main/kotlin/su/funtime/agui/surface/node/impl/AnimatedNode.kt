package su.funtime.agui.surface.node.impl

import su.funtime.agui.surface.animation.AnimationBuilder
import su.funtime.agui.surface.node.*

class AnimatedNode(private val base: GUINode, private val frames: AnimationBuilder<ItemStyle.() -> Unit>.() -> Unit) : GUINode {
    override fun configure(builder: NodeBuilder) {
        base.configure(builder)
        builder.animation(frames)
    }
}
