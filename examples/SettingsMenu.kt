package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

import kotlin.time.Duration.Companion.milliseconds

class SettingsMenu(plugin: FunMenu) : SingleGUISurface(3, plugin) {
    private var enabled by state(false)
    override fun onUpdateNodes() {
        title { !"Настройки" }
        iconAt(13) {
            type(if (enabled) Material.LIME_DYE else Material.GRAY_DYE)
            name(if (enabled) "<green>Включено" else "<red>Выключено")
            cooldown(500.milliseconds)
            onClick { enabled = !enabled; updateNode() }
        }
        backButton(22)
    }
}
