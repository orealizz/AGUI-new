package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

class DynamicMenu(plugin: FunMenu) : SingleGUISurface(3, plugin) {
    override fun onUpdateNodes() {
        title { !"Игрок" }
        iconAt(13, Material.CLOCK) {
            visibleIf { player.isOnline }
            name("<gold>Пинг: ${player.ping} мс")
            updateEvery(20)
        }
        backButton(22)
    }
}
