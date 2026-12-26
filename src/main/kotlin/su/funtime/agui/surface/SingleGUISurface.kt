package su.funtime.agui.surface

import org.bukkit.event.inventory.InventoryType
import org.bukkit.plugin.Plugin

open class SingleGUISurface : GUISurface {
    constructor(rows: Int, owner: Plugin) : super(rows, owner)
    constructor(type: InventoryType, owner: Plugin) : super(1, owner, type)
}
