package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

object CommonNodes {
    val back = iconNode {
        type(Material.ARROW)
        name("FF6600".hex + "Назад")
        onClick { back() }
    }
    val close = iconNode {
        type(Material.BARRIER)
        name("FF0000".hex + "Закрыть")
        onClick { close() }
    }
    val decoration = iconNode {
        type(Material.GRAY_STAINED_GLASS_PANE)
        name(!" ")
        allFlags()
    }
}
