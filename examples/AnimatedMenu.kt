package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

class AnimatedMenu(plugin: FunMenu) : SingleGUISurface(3, plugin) {
    override fun onUpdateNodes() {
        titleAnimation {
            interval(20)
            frame { !"Награда" }
            frame { !"Награда ★" }
            repeatForever()
        }
        iconsAt(11, 13, 15) {
            name("FF6600".hex + "Ежедневная награда")
            animation {
                interval(5)
                frame { type(Material.CHEST) }
                frame(10) { type(Material.ENDER_CHEST); glow() }
                frame { type(Material.TRAPPED_CHEST) }
                pingPong()
                repeatForever()
            }
        }
        iconAt(22, CommonNodes.back)
    }
}
