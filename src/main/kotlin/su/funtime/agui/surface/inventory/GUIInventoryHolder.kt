package su.funtime.agui.surface.inventory

import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import su.funtime.agui.surface.GUISurface

class GUIInventoryHolder internal constructor(val surface: GUISurface) : InventoryHolder {
    internal var container: Inventory? = null
    override fun getInventory() = checkNotNull(container) { "Инвентарь ещё не создан" }
}
