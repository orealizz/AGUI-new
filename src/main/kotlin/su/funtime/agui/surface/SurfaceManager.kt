package su.funtime.agui.surface

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import su.funtime.agui.AdrenalinGUI
import su.funtime.agui.input.InputSession
import su.funtime.agui.surface.animation.AnimationManager
import su.funtime.agui.surface.interaction.click.ClickContext
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal class SurfaceManager(val plugin: AdrenalinGUI) {
    val scheduler = AnimationManager()
    val active = mutableMapOf<UUID, GUISurface>()
    private val history = mutableMapOf<UUID, ArrayDeque<GUISurface>>()
    val inputs = ConcurrentHashMap<Player, InputSession<*>>()
    val hooks = mutableMapOf<Plugin, MutableList<MenuObserver>>()
    var limit = 32
    var diagnostics = false
    var nanos = 0L
    var inEvent = false
    fun pulse() {
        val start = if (diagnostics) System.nanoTime() else 0
        scheduler.pulse()
        if (inputs.isNotEmpty()) {
            val now = System.nanoTime()
            inputs.forEach { (player, session) ->
                if (now - session.started >= session.duration.inWholeNanoseconds) submit(player, session, null)
            }
        }
        if (diagnostics) nanos = System.nanoTime() - start
    }
    fun later(block: () -> Unit) { Bukkit.getScheduler().runTask(plugin, Runnable(block)) }
    private fun main() = check(Bukkit.isPrimaryThread()) { "Меню доступны только в основном потоке" }
    fun change(menu: GUISurface, action: () -> Unit) {
        main()
        val rev = menu.revision
        if (inEvent) later { if (menu.revision == rev && menu.isOpen) change(menu, action) }
        else if (menu.isOpen) {
            try { action() } catch (e: Exception) { close(menu); throw e }
        }
    }
    private fun safe(owner: Plugin, action: () -> Unit) {
        try { action() } catch (e: Exception) { owner.getSLF4JLogger().error("Ошибка обработчика GUI", e) }
    }
    fun notifyHooks(action: (MenuObserver) -> Unit) {
        if (hooks.isEmpty()) return
        hooks.toList().forEach { (owner, list) -> list.toList().forEach { safe(owner) { action(it) } } }
    }
    fun open(menu: GUISurface, player: Player, remember: Boolean = true) {
        main()
        val id = player.uniqueId
        if (inEvent) {
            val previous = active[id]
            later { if (player.isOnline && menu.owner.isEnabled && active[id] === previous && !menu.disposed) open(menu, player, remember) }
            return
        }
        check(!menu.disposed && menu.owner.isEnabled) { "Меню или владелец отключены" }
        check(menu.identity == null || menu.identity == id) { "Создайте отдельное меню для каждого игрока" }
        menu.identity = id
        inputs.remove(player)?.let { if (it.menu !== menu) destroy(it.menu) }
        history[id]?.let { it.remove(menu); if (it.isEmpty()) history.remove(id) }
        active[id]?.let { previous ->
            if (previous === menu) return menu.update()
            hide(previous, true)
            if (remember) {
                val stack = history.getOrPut(id) { ArrayDeque() }
                stack.addLast(previous)
                if (stack.size > limit) destroy(stack.removeFirst())
            } else destroy(previous)
        }
        active[id] = menu
        menu.viewer = player
        try {
            menu.render()
            menu.onOpen()
            if (menu.isOpen) notifyHooks { it.opened(menu) }
        } catch (e: Exception) { close(menu); throw e }
    }
    private fun hide(menu: GUISurface, physical: Boolean) {
        val player = menu.viewer ?: return
        if (!active.remove(player.uniqueId, menu)) return
        try {
            menu.prepareClose()
            if (physical && player.openInventory.topInventory == menu.view) player.closeInventory()
            safe(menu.owner) { menu.onClose() }
            notifyHooks { it.closed(menu) }
        } finally { menu.detach() }
    }
    private fun clear(id: UUID) { history.remove(id)?.forEach(::destroy) }
    fun close(menu: GUISurface, physical: Boolean = true) {
        main()
        if (inEvent && physical) { change(menu) { close(menu) }; return }
        val id = menu.identity ?: return
        if (active[id] === menu) { hide(menu, physical); clear(id) }
        else if (inputs.entries.removeIf { it.value.menu === menu }) clear(id)
    }
    fun back(menu: GUISurface) = change(menu) {
        val previous = history[menu.identity]?.removeLastOrNull()
        if (previous == null) close(menu) else open(previous, menu.player, false)
    }
    fun reopen(menu: GUISurface) {
        main()
        val player = menu.viewer ?: menu.identity?.let(Bukkit::getPlayer) ?: return
        open(menu, player)
    }
    private fun destroy(menu: GUISurface) {
        if (menu.disposed) return
        menu.disposed = true
        menu.cooldowns.clear()
        safe(menu.owner) { menu.onDispose() }
    }
    fun dispose(menu: GUISurface) {
        main()
        if (inEvent) { later { dispose(menu) }; return }
        close(menu)
        menu.identity?.let { id -> history[id]?.let { it.remove(menu); if (it.isEmpty()) history.remove(id) } }
        destroy(menu)
    }
    fun request(session: InputSession<*>) {
        val player = session.menu.player
        hide(session.menu, true)
        session.started = System.nanoTime()
        inputs[player] = session
        player.sendMessage(session.prompt)
    }
    fun submit(player: Player, session: InputSession<*>, raw: String?) {
        if (!inputs.remove(player, session)) return
        val menu = session.menu
        menu.viewer = player
        try { safe(menu.owner) { session.finish(raw) } }
        finally {
            if (!menu.isOpen) menu.viewer = null
            if (active[player.uniqueId] == null) clear(player.uniqueId)
        }
    }
    fun quit(player: Player) {
        val id = player.uniqueId
        active[id]?.let { hide(it, true); destroy(it) }
        inputs.remove(player)?.let { destroy(it.menu) }
        clear(id)
    }
    fun closeAll(owner: Plugin?) {
        main()
        if (inEvent) { later { closeAll(owner) }; return }
        fun matches(menu: GUISurface) = owner == null || menu.owner === owner
        active.values.filter(::matches).forEach(::dispose)
        inputs.values.map { it.menu }.filter(::matches).forEach(::dispose)
        history.values.flatMap { it.toList() }.filter(::matches).forEach(::dispose)
    }
}

interface MenuObserver {
    fun opened(surface: GUISurface) {}
    fun closed(surface: GUISurface) {}
    fun clicked(context: ClickContext) {}
}
