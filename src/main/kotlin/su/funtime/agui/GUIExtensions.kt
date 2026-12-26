@file:JvmName("Menus")
package su.funtime.agui

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import su.funtime.library.text.TextFormatter
import su.funtime.library.text.TextFormat
import su.funtime.library.text.placeholder.PlaceholderContext
import su.funtime.library.text.placeholder.PlaceholderParser
import java.util.function.Consumer
import kotlin.reflect.KProperty
import su.funtime.agui.surface.animation.AnimationBuilder
import su.funtime.agui.surface.node.ItemStyle

typealias GUISurface = su.funtime.agui.surface.GUISurface
typealias SingleGUISurface = su.funtime.agui.surface.SingleGUISurface
typealias MultiGUISurface = su.funtime.agui.surface.MultiGUISurface
typealias NodeBuilder = su.funtime.agui.surface.node.NodeBuilder
typealias IconNode = su.funtime.agui.surface.node.impl.IconNode
typealias GUINode = su.funtime.agui.surface.node.GUINode
typealias ClickContext = su.funtime.agui.surface.interaction.click.ClickContext
typealias GUIPattern = su.funtime.agui.surface.pattern.GUIPattern
typealias GUIConfigFile = su.funtime.agui.configuration.gui.GUIConfigFile
typealias GUIConfigLoader = su.funtime.agui.configuration.gui.GUIConfigLoader

@DslMarker annotation class GuiDsl
private val legacy = Regex("[&§](?:#[a-fA-F0-9]{6}|[0-9a-fA-Fk-oK-OrR])")
private val literalTexts = object : LinkedHashMap<String, Component>(256, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Component>) = size > 4096
}

fun text(value: String, player: Player? = null): Component {
    if ('<' !in value && '%' !in value) {
        synchronized(literalTexts) {
            return literalTexts.getOrPut(value) {
                val format = if (legacy.containsMatchIn(value)) TextFormat.LEGACY else TextFormat.MINI_MESSAGE
                TextFormatter.trusted(value, format)
            }
        }
    }
    val format = if ('<' !in value && legacy.containsMatchIn(value)) TextFormat.LEGACY else TextFormat.MINI_MESSAGE
    return if (player == null) TextFormatter.format(value, format) else TextFormatter.format(value, format, player)
}
private fun Component.mayContainPlaceholders(): Boolean {
    if (this !is TextComponent || hoverEvent() != null) return true
    if ('%' in content() || '<' in content()) return true
    for (child in children()) if (child.mayContainPlaceholders()) return true
    return false
}

internal fun Component.resolve(player: Player): Component =
    if (mayContainPlaceholders()) PlaceholderParser.parse(this, PlaceholderContext(player)) else this
operator fun String.not() = text(this)
val String.hex: TextColor get() = requireNotNull(TextColor.fromHexString("#" + removePrefix("#"))) { "Неверный HEX-цвет: $this" }
operator fun TextColor.plus(value: Any) = Component.empty().append(
    (if (value is Component) value else Component.text(value.toString())).color(this)
)
operator fun Component.plus(color: TextColor) = ColoredPrefix(this, color)
class ColoredPrefix(private val prefix: Component, private val color: TextColor) {
    operator fun plus(value: Any) = prefix.append(color + value)
}
operator fun Component.plus(value: Any?) = append(if (value is Component) value else Component.text(value.toString()))
class State<T>(var value: T) {
    operator fun getValue(receiver: Any?, property: KProperty<*>) = value
    operator fun setValue(receiver: Any?, property: KProperty<*>, next: T) { value = next }
}
fun <T> state(value: T) = State(value)
fun iconNode(block: NodeBuilder.() -> Unit) = IconNode(block)
fun menu(plugin: Plugin, rows: Int, block: SingleGUISurface.() -> Unit): SingleGUISurface =
    object : SingleGUISurface(rows, plugin) {
        override fun onUpdateNodes() = block()
    }
fun create(plugin: Plugin, rows: Int, builder: Consumer<SingleGUISurface>) = menu(plugin, rows) { builder.accept(this) }
fun node(builder: Consumer<NodeBuilder>) = iconNode { builder.accept(this) }
fun fromConfig(id: String) = AdrenalinGUI.configMenu(id)
fun fromConfig(id: String, symbol: Char) = fromConfig(id).node(symbol)


class NodeTemplate<T> internal constructor(private val body: NodeBuilder.(T) -> Unit) {
    operator fun invoke(argument: T): IconNode = iconNode { body(argument) }
    fun create(argument: T) = invoke(argument)
}
@JvmOverloads fun frame(animation: AnimationBuilder<ItemStyle.() -> Unit>, duration: Int = 0, style: Consumer<ItemStyle>) {
    if (duration == 0) animation.frame { style.accept(this) }
    else animation.frame(duration) { style.accept(this) }
}
fun <T> nodeTemplate(body: NodeBuilder.(T) -> Unit) = NodeTemplate(body)
fun <T> templateBuilder(body: java.util.function.BiConsumer<NodeBuilder, T>) =
    nodeTemplate<T> { value -> body.accept(this, value) }
