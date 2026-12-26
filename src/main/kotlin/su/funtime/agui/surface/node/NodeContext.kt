package su.funtime.agui.surface.node

import su.funtime.agui.surface.GUISurface

open class NodeContext(val surface: GUISurface, val slot: Int) {
    var templateName: String? = null
        internal set
    var arguments: Map<String, String> = emptyMap()
        internal set
    fun arg(name: String): String = requireNotNull(arguments[name]) {
        "В слоте $slot нет аргумента '$name' (шаблон: $templateName)"
    }
    val player get() = surface.player
}
