package su.funtime.agui.surface.interaction

import io.papermc.paper.event.player.AsyncChatEvent
import org.bukkit.entity.Player
import org.bukkit.event.*
import org.bukkit.event.inventory.*
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.event.server.PluginDisableEvent
import su.funtime.agui.surface.SurfaceManager
import su.funtime.agui.surface.interaction.click.ClickContext
import su.funtime.library.extension.toPlain

internal class InteractionListener(private val manager: SurfaceManager) : Listener {
    @EventHandler(priority = EventPriority.HIGHEST)
    fun click(event: InventoryClickEvent) {
        val menu = manager.active[event.whoClicked.uniqueId] ?: return
        if (menu.view != event.view.topInventory || event.isCancelled) return
        val slot = event.rawSlot
        val nodes = menu.nodes
        if ((slot in nodes.editable || (nodes.editable.isNotEmpty() && slot >= menu.size)) &&
            (event.click == ClickType.LEFT || event.click == ClickType.RIGHT)) return
        event.isCancelled = true
        val builder = nodes.active[slot] ?: return
        manager.inEvent = true
        try {
            if (!builder.visible(builder)) { menu.updateNode(slot); return }
            if (!builder.enabled(builder)) return
            val key = if (builder.cooldownNanos > 0) menu.pageKey to slot else null
            val now = if (key != null) System.nanoTime() else 0L
            if (key != null && menu.cooldowns[key]?.let { now - it < builder.cooldownNanos } == true) return
            val context = ClickContext(menu, event, nodes.definitions.getValue(slot), builder)
            manager.notifyHooks { it.clicked(context) }
            if (context.cancelled) return
            val action = builder.handler(event.click) ?: return
            if (key != null) menu.cooldowns[key] = now
            action(context)
        } finally { event.isCancelled = true; manager.inEvent = false }
    }
    @EventHandler(priority = EventPriority.HIGHEST)
    fun drag(event: InventoryDragEvent) {
        val menu = manager.active[event.whoClicked.uniqueId] ?: return
        if (menu.view == event.view.topInventory && event.rawSlots.any { it !in menu.nodes.editable }) event.isCancelled = true
    }
    @EventHandler fun close(event: InventoryCloseEvent) {
        val menu = manager.active[event.player.uniqueId] ?: return
        if (menu.transitioning || event.inventory != menu.view) return
        manager.inEvent = true
        try { manager.close(menu, false) } finally { manager.inEvent = false }
    }
    @EventHandler(priority = EventPriority.LOWEST)
    fun chat(event: AsyncChatEvent) {
        val player = event.player
        val session = manager.inputs[player] ?: return
        event.isCancelled = true
        val raw = event.originalMessage().toPlain()
        manager.later { manager.submit(player, session, raw) }
    }
    @EventHandler fun quit(event: PlayerQuitEvent) = manager.quit(event.player)
    @EventHandler fun disable(event: PluginDisableEvent) {
        manager.hooks.remove(event.plugin)
        manager.closeAll(event.plugin)
    }
}
