package su.funtime.agui.surface.interaction

import org.bukkit.event.inventory.ClickType

enum class InteractionType {
    PRIMARY, SHIFT, SPECIAL;
    companion object {
        @JvmStatic fun of(click: ClickType) = when (click) {
            ClickType.LEFT, ClickType.RIGHT -> PRIMARY
            ClickType.SHIFT_LEFT, ClickType.SHIFT_RIGHT -> SHIFT
            else -> SPECIAL
        }
    }
}
