package su.funtime.agui.surface.animation.impl

import su.funtime.agui.surface.animation.GUIAnimation
import su.funtime.agui.surface.node.ItemStyle
import su.funtime.agui.surface.node.NodeBuilder
import org.bukkit.inventory.ItemStack

internal object FrameAnimation {
    fun prepare(node: NodeBuilder, base: ItemStack): GUIAnimation<ItemStack>? = node.animation?.build { frame ->
        ItemStyle(node.surface, node.slot).apply(frame).build(base)
    }
}
