package su.funtime.agui.configuration.gui

import com.google.gson.JsonObject
import org.bukkit.plugin.Plugin
import su.funtime.agui.*
import su.funtime.agui.surface.node.ItemStyle

class GUIConfigFile internal constructor(
    val id: String, val title: String, val rows: Int, val pattern: GUIPattern,
    private val styles: Map<Char, ConfigStyle>, private val meta: JsonObject,
    private val templates: Map<String, JsonObject>
) {
    val metadata get() = meta.deepCopy()
    fun node(symbol: Char): IconNode {
        val style = requireNotNull(styles[symbol]) { "В '$id' нет ноды '$symbol'" }
        return iconNode { applyBound(style, this) }
    }
    fun applyStyle(symbol: Char, target: ItemStyle) {
        applyBound(requireNotNull(styles[symbol]) { "В '$id' нет ноды '$symbol'" }, target)
    }
    internal fun requireTemplate(name: String) {
        require(name in templates) { "В '$id' нет шаблона '$name'" }
    }
    private fun applyBound(style: ConfigStyle, target: ItemStyle) {
        style.applyTo(target)
        target.templateName = style.templateName
        target.arguments = style.arguments
        val name = style.templateName ?: return
        if (target is NodeBuilder && target.surface.nodes.config === this) {
            target.surface.nodes.templateBlocks[name]?.invoke(target)
        }
    }
    private fun bind(name: String, arguments: Map<String, Any>) =
        ConfigStyle("$id/$name", requireNotNull(templates[name]) { "В '$id' нет шаблона '$name'" }, arguments, name)
    fun template(name: String, arguments: Map<String, Any>): IconNode {
        val bound = bind(name, arguments)
        return iconNode { applyBound(bound, this) }
    }
    fun template(name: String, vararg arguments: Pair<String, Any>) = template(name, mapOf(*arguments))
    internal fun applyTemplate(name: String, arguments: Map<String, Any>, target: ItemStyle) =
        applyBound(bind(name, arguments), target)
    fun applyTo(surface: GUISurface) {
        require(surface.size == rows * 9) { "Размер меню '$id' не совпадает с размером поверхности" }
        surface.nodes.config = this
        surface.title(title)
        styles.keys.forEach { surface.iconsAt(pattern.positions(it), node(it)) }
    }
    @JvmOverloads fun create(owner: Plugin, block: SingleGUISurface.() -> Unit = {}) =
        menu(owner, rows) { applyTo(this); block() }
}
