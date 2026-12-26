package su.funtime.agui.surface.node.impl

import su.funtime.agui.surface.node.*

class DynamicNode(private val ticks: Int, private val base: GUINode) : GUINode {
    override fun configure(builder: NodeBuilder) {
        base.configure(builder)
        builder.updateEvery(ticks)
    }
}
