package su.funtime.agui

import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import org.bukkit.plugin.java.JavaPlugin
import su.funtime.agui.command.gui.*
import su.funtime.agui.configuration.PluginConfiguration
import su.funtime.agui.surface.MenuObserver
import su.funtime.agui.surface.SurfaceManager
import su.funtime.agui.surface.interaction.InteractionListener
import java.util.function.Function

class AdrenalinGUI : JavaPlugin() {
    internal var menus = emptyMap<String, GUIConfigFile>()
    override fun onEnable() {
        manager = SurfaceManager(this)
        saveDefaultConfig()
        if (!dataFolder.resolve("menus/example.json").exists()) saveResource("menus/example.json", false)
        applyMenus(GUIConfigLoader.directory(dataFolder.resolve("menus")))
        server.pluginManager.registerEvents(InteractionListener(manager), this)
        server.scheduler.runTaskTimer(this, Runnable(manager::pulse), 1L, 1L)
        GUICommandManager(this).register()
    }
    private var loading = false
    internal fun reloadMenus(done: (Throwable?) -> Unit) {
        check(!loading) { "Меню уже загружаются" }
        loading = true
        val directory = dataFolder.resolve("menus")
        val scheduler = server.scheduler
        scheduler.runTaskAsynchronously(this, Runnable {
            val files = runCatching { GUIConfigLoader.readFiles(directory) }
            scheduler.runTask(this, Runnable {
                loading = false
                done(files.mapCatching { applyMenus(GUIConfigLoader.compile(it)) }.exceptionOrNull())
            })
        })
    }
    private fun applyMenus(loaded: Map<String, GUIConfigFile>) {
        reloadConfig()
        val settings = PluginConfiguration(config)
        manager.limit = settings.historyLimit
        manager.diagnostics = settings.diagnostics
        menus = loaded
    }
    override fun onDisable() {
        manager.closeAll(null)
        manager.hooks.clear()
        menus = emptyMap()
    }
    companion object {
        internal lateinit var manager: SurfaceManager
        @JvmStatic fun configMenu(id: String) = requireNotNull(manager.plugin.menus[id]) { "Нет меню '$id'" }
        @JvmStatic fun getSurface(player: Player) = manager.active[player.uniqueId]
        @JvmStatic fun hasSurface(player: Player) = getSurface(player) != null
        @JvmStatic fun close(player: Player) { getSurface(player)?.close() ?: manager.inputs[player]?.menu?.close() }
        @JvmStatic @JvmOverloads fun closeAll(owner: Plugin? = null) = manager.closeAll(owner)
        @JvmStatic fun getSurfaces(owner: Plugin) = manager.active.values.filter { it.owner === owner }
        @JvmStatic fun observe(owner: Plugin, observer: MenuObserver): AutoCloseable {
            val list = manager.hooks.getOrPut(owner) { mutableListOf() }
            list.add(observer)
            return AutoCloseable { list.remove(observer) }
        }
        @JvmStatic @JvmOverloads fun registerCommand(owner: JavaPlugin, name: String, permission: String? = null,
                                                    factory: Function<Player, GUISurface>) {
            GUICommandRegistry.register(owner, name, permission, factory)
        }
    }
}
