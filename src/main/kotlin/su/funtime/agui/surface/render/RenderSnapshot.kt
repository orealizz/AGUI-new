package su.funtime.agui.surface.render

import org.bukkit.inventory.ItemStack

internal class RenderSnapshot {
    private val slots = mutableMapOf<Int, ItemStack>()
    fun contains(slot: Int) = slot in slots
    fun clear() = slots.clear()
    fun changed(slot: Int, next: ItemStack?): Boolean {
        if (slots[slot] == next) return false
        if (next == null) slots.remove(slot) else slots[slot] = next
        return true
    }
}
