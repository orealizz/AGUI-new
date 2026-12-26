package su.funtime.agui.surface.interaction.click

import org.bukkit.Bukkit
import org.bukkit.Sound
import org.bukkit.event.inventory.InventoryClickEvent
import su.funtime.agui.*
import su.funtime.agui.input.InputSession
import su.funtime.agui.surface.node.NodeContext

@GuiDsl
class ClickContext internal constructor(surface: GUISurface, val event: InventoryClickEvent, val node: GUINode, source: NodeContext) :
    NodeContext(surface, event.rawSlot) {
    init {
        templateName = source.templateName
        arguments = source.arguments
    }
    val clickType get() = event.click
    val cursor get() = event.cursor
    internal var cancelled = false
    fun cancel() { cancelled = true; event.isCancelled = true }
    fun close() = surface.close()
    fun back() = surface.back()
    fun reopen() = surface.reopen()
    fun open(menu: GUISurface) = menu.open(player)
    fun openPage(id: String) = requireNotNull(surface as? MultiGUISurface) { "Ожидается MultiGUISurface" }.openPage(id)
    fun update() = surface.update()
    @JvmOverloads fun updateNode(index: Int = slot) = surface.updateNode(index)
    fun sound(value: Sound) = player.playSound(player.location, value, 1f, 1f)
    fun command(value: String) {
        val sender = player
        surface.manager.later { if (sender.isOnline && surface.owner.isEnabled) sender.performCommand(value.removePrefix("/")) }
    }
    fun consoleCommand(value: String) {
        surface.manager.later { if (surface.owner.isEnabled) Bukkit.dispatchCommand(Bukkit.getConsoleSender(), value.removePrefix("/")) }
    }
    private fun <T : Any> input(parse: (String) -> T?, block: InputSession<T>.() -> Unit) {
        val session = InputSession(surface, parse).apply(block)
        surface.manager.change(surface) { surface.manager.request(session) }
    }
    fun inputString(configure: java.util.function.Consumer<InputSession<String>>) = requestString { configure.accept(this) }
    fun inputInt(configure: java.util.function.Consumer<InputSession<Int>>) = requestInt { configure.accept(this) }
    fun inputDouble(configure: java.util.function.Consumer<InputSession<Double>>) = requestDouble { configure.accept(this) }
    fun requestInput(block: InputSession<String>.() -> Unit) = input({ it }, block)
    fun requestString(block: InputSession<String>.() -> Unit) = requestInput(block)
    fun requestInt(block: InputSession<Int>.() -> Unit) = input(String::toIntOrNull, block)
    fun requestDouble(block: InputSession<Double>.() -> Unit) = input({ it.toDoubleOrNull()?.takeIf(Double::isFinite) }, block)
}
