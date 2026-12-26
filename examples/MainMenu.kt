package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

class MainMenu(private val plugin: FunMenu) : SingleGUISurface(3, plugin) {
    override fun onUpdateNodes() {
        val config = AdrenalinGUI.configMenu("testers")
        fromConfig(config)
        val links = listOf<Pair<String, () -> GUISurface>>(
            "Помощь" to { HelpMenu(plugin) }, "Анимация" to { AnimatedMenu(plugin) },
            "Шаблоны" to { TemplateMenu(plugin) }, "Настройки" to { SettingsMenu(plugin) },
            "Ввод" to { InputMenu(plugin) }, "Обновление" to { DynamicMenu(plugin) },
            "Java" to { JavaMenu(plugin) }
        )
        links.forEachIndexed { index, (label, create) ->
            iconAt(10 + index, config.node('X')) {
                name("FF0000".hex + "[★] " + "FF6600".hex + label)
                onClick { open(create()) }
            }
        }
        iconAt(22, CommonNodes.close)
    }
}
