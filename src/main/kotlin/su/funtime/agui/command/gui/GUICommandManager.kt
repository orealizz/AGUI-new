package su.funtime.agui.command.gui

import su.funtime.agui.AdrenalinGUI
import su.funtime.agui.command.GuisCommand

internal class GUICommandManager(private val plugin: AdrenalinGUI) {
    fun register() {
        val command = requireNotNull(plugin.getCommand("agui")) { "Не объявлена команда agui" }
        val executor = GuisCommand(plugin)
        command.setExecutor(executor)
        command.tabCompleter = executor
    }
}
