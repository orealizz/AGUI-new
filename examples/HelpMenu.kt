package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

class HelpMenu(plugin: FunMenu) : MultiGUISurface(3, plugin) {
    override fun onUpdateNodes() {
        page("main") {
            title { !"Помощь" }
            iconAt(13, Material.GOLD_INGOT) {
                name("<gold>Экономика")
                onClick { openPage("economy") }
            }
            backButton(22)
        }
        page("economy", 4) {
            title { !"Экономика" }
            iconAt(13) {
                type(Material.SUNFLOWER)
                lore { line("/balance"); empty(); line("/pay") }
            }
            backButton(31)
        }
    }
}
