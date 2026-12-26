package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

class FunMenu : org.bukkit.plugin.java.JavaPlugin() {
    override fun onEnable() {
        registerCommand("aguiselftest", io.papermc.paper.command.brigadier.BasicCommand { source, _ ->
            if (source.sender === server.consoleSender) ServerCheck(this).run()
        })
        val commands = mapOf<String, () -> GUISurface>(
            "guitest" to { MainMenu(this) }, "guihelp" to { HelpMenu(this) },
            "guianim" to { AnimatedMenu(this) }, "guitemplates" to { TemplateMenu(this) },
            "guisettings" to { SettingsMenu(this) }, "guiinput" to { InputMenu(this) },
            "guidynamic" to { DynamicMenu(this) }, "guijava" to { JavaMenu(this) }
        )
        commands.forEach { (name, create) -> AdrenalinGUI.registerCommand(this, name, "agui.test") { create() } }
    }
}
