package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

class TemplateMenu(plugin: FunMenu) : SingleGUISurface(3, plugin) {
    private val warp = nodeTemplate<String> { warpName ->
        type(Material.MINECART)
        name("FFFF00".hex + warpName)
        loreLine("Нажмите, чтобы телепортироваться.")
    }

    override fun onUpdateNodes() {
        val config = AdrenalinGUI.configMenu("testers")
        fromConfig(config) {
            template("warp") {
                onClick {
                    val warpName = arg("warpName")
                    command("warp $warpName")
                }
            }
            node('A') { glow() }
        }
        title("<gold>Шаблоны предметов")
        iconAt(12, config.template("warp", "warpName" to "Шахта"))
        iconAt(13) {
            template(config, "warp", "warpName" to "Арена")
            glow()
        }
        iconAt(14, warp("Рынок"))
        iconAt(15, warp("Спавн")) {
            onClick { command("spawn") }
        }
        backButton(22)
    }
}
