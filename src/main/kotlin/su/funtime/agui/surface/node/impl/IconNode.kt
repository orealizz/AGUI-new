package su.funtime.agui.surface.node.impl

import su.funtime.agui.surface.node.*

class IconNode internal constructor(private val block: NodeBuilder.() -> Unit) : GUINode {
    override fun configure(builder: NodeBuilder) = builder.block()
}
