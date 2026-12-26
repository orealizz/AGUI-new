package su.funtime.agui.surface.render

import org.bukkit.inventory.ItemStack
import su.funtime.agui.surface.GUISurface

internal class RenderContext(val surface: GUISurface) {
    val nodes get() = surface.nodes
    fun write(slot: Int, item: ItemStack?) {
        if (nodes.snapshot.changed(slot, item)) surface.inventory.setItem(slot, item)
    }
}
