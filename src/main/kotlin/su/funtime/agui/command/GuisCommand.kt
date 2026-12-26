package su.funtime.agui.command

import org.bukkit.command.*
import org.bukkit.entity.Player
import su.funtime.agui.*

internal class GuisCommand(private val plugin: AdrenalinGUI) : TabExecutor {
    private val options = listOf("open","inspect","close","list","reload","stats")
    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String>? =
        when {
            args.size == 1 -> options.filter { it.startsWith(args[0]) }
            args.size == 2 && args[0] == "open" -> plugin.menus.keys.filter { it.startsWith(args[1]) }
            else -> null
        }
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val manager = AdrenalinGUI.manager
        fun info(line: String) = sender.sendMessage(text("<#FF6600>[i] <#FFFFE6>").append(net.kyori.adventure.text.Component.text(line)))
        fun target(i: Int) = requireNotNull(if (args.size > i) plugin.server.getPlayerExact(args[i]) else sender as? Player) { "Укажите игрока онлайн" }
        try {
            when (args.firstOrNull()) {
                "open" -> AdrenalinGUI.configMenu(args.getOrNull(1) ?: return false).create(plugin).open(target(2))
                "close" -> AdrenalinGUI.close(target(1))
                "list" -> info("JSON: ${plugin.menus.keys.joinToString()}. Открыто: ${manager.active.size}")
                "inspect" -> {
                    val menu = requireNotNull(AdrenalinGUI.getSurface(target(1))) { "Нет открытого меню" }
                    info("${menu.owner.name} / ${menu.javaClass.name}, нод: ${menu.nodes.active.size}, анимаций: ${menu.nodes.animations.size}")
                }
                "stats" -> {
                    val all = manager.active.values
                    val timing = if (manager.diagnostics) "${manager.nanos / 1000} мкс" else "замеры выключены"
                    info("Меню: ${all.size}, нод: ${all.sumOf { it.nodes.active.size }}, анимаций: ${all.sumOf { it.nodes.animations.size }}, задач: ${manager.scheduler.count}, последний тик GUI: $timing")
                }
                "reload" -> plugin.reloadMenus { error ->
                    if (error == null) sender.sendMessage(text("<#00FF00>[✔] <#FFFFE6>Настройки и меню обновлены"))
                    else sender.sendMessage(text("<#FF0000>[✘] ").append(net.kyori.adventure.text.Component.text(error.message ?: "Ошибка загрузки")))
                }
                else -> return false
            }
        } catch (e: Exception) {
            sender.sendMessage(text("<#FF0000>[✘] ").append(net.kyori.adventure.text.Component.text(e.message ?: "Ошибка меню")))
        }
        return true
    }
}
