package su.funtime.agui.surface.inventory

import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.event.inventory.InventoryType

internal object InventoryFactory {
    fun open(menu: su.funtime.agui.GUISurface, type: InventoryType, size: Int, title: Component): org.bukkit.inventory.Inventory {
        val player = menu.player
        if (!type.isCreatable) {
            val native = requireNotNull(type.menuType) { "Нет окна Paper для $type" }.typed().create(player, title)
            player.openInventory(native)
            check(player.openInventory.topInventory == native.topInventory) { "Открытие меню отменено" }
            return native.topInventory
        }
        val holder = GUIInventoryHolder(menu)
        val next = if (type == InventoryType.CHEST) Bukkit.createInventory(holder, size, title)
            else Bukkit.createInventory(holder, type, title)
        holder.container = next
        val opened = player.openInventory(next)
        check(opened?.topInventory == next) { "Открытие меню отменено" }
        return next
    }
    fun width(type: InventoryType) = when(type) {
        InventoryType.CHEST, InventoryType.BARREL, InventoryType.SHULKER_BOX, InventoryType.ENDER_CHEST -> 9
        InventoryType.DISPENSER, InventoryType.DROPPER, InventoryType.CRAFTER -> 3
        else -> type.defaultSize
    }
}
