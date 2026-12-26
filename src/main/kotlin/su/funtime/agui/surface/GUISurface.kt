package su.funtime.agui.surface

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import su.funtime.agui.*
import su.funtime.agui.surface.animation.*
import su.funtime.agui.surface.inventory.InventoryFactory
import su.funtime.agui.surface.render.*
import su.funtime.agui.surface.node.NodeRegistry
import su.funtime.agui.surface.pattern.PatternParser
import java.util.UUID
import java.util.function.Consumer

abstract class GUISurface @JvmOverloads constructor(
    val rows: Int, val owner: Plugin, val type: InventoryType = InventoryType.CHEST
) {
    init {
        require(rows in 1..6) { "Ожидается от 1 до 6 рядов" }
        require(type.isCreatable || type.menuType != null) { "Paper не поддерживает создание инвентаря $type" }
    }
    internal val manager get() = AdrenalinGUI.manager
    internal val nodes = NodeRegistry()
    internal var viewer: Player? = null
    internal var identity: UUID? = null
    internal var disposed = false
    internal var revision = 0L
    internal var transitioning = false
    internal var view: Inventory? = null
    val inventory get() = checkNotNull(view) { "Инвентарь закрыт" }
    val player get() = checkNotNull(viewer) { "Нет активного зрителя" }
    val isOpen get() = viewer != null && view != null && !disposed
    private val width = InventoryFactory.width(type)
    internal var size = if (type == InventoryType.CHEST) rows * 9 else type.defaultSize
    private var caption: () -> Component = { type.defaultTitle() }
    private var shownTitle: Component? = null
    private var titleFrames: AnimationBuilder<() -> Component>? = null
    internal val cooldowns = mutableMapOf<Pair<Any, Int>, Long>()
    internal open val pageKey: Any get() = Unit
    open fun onOpen() {}
    open fun onClose() {}
    open fun onUpdateNodes() {}
    open fun onDispose() {}
    internal open fun define() = onUpdateNodes()
    fun open(player: Player) = manager.open(this, player)
    fun close() = manager.close(this)
    fun dispose() = manager.dispose(this)
    fun reopen() = manager.reopen(this)
    open fun back() = manager.back(this)
    fun update() = manager.change(this) { render() }
    fun updateTitle() = manager.change(this) { displayTitle(caption().resolve(player)) }
    fun updateNode(slot: Int) = manager.change(this) { refresh(checked(slot)) }
    fun updateNodes(slots: Iterable<Int>) = manager.change(this) { slots.forEach { refresh(checked(it)) } }
    fun updateNodes(vararg slots: Int) = updateNodes(slots.asIterable())
    fun title(value: Component) { caption = { value } }
    fun title(value: String) { caption = { text(value) } }
    fun title(block: () -> Any) { caption = { when(val v = block()) { is Component -> v; else -> text(v.toString()) } } }
    fun titleAnimation(block: AnimationBuilder<() -> Component>.() -> Unit) {
        titleFrames = AnimationBuilder<() -> Component>().apply(block)
    }
    fun animation(slot: Int) = nodes.animations[slot]
    fun titleAnimation() = animation(-1)
    fun newPattern(pattern: String) = PatternParser.parse(pattern, size / width, width)
    fun fromConfig(file: GUIConfigFile) = file.applyTo(this)
    fun fromConfig(id: String) = fromConfig(AdrenalinGUI.configMenu(id))
    fun fromConfig(file: GUIConfigFile, block: GUISurface.() -> Unit) {
        fromConfig(file)
        block()
    }
    fun fromConfig(id: String, block: GUISurface.() -> Unit) = fromConfig(AdrenalinGUI.configMenu(id), block)
    fun template(name: String, block: NodeBuilder.() -> Unit) {
        val config = checkNotNull(nodes.config) { "Перед template('$name') загрузите меню через fromConfig" }
        config.requireTemplate(name)
        nodes.templateBlocks[name] = block
    }
    fun onTemplateClick(name: String, handler: su.funtime.agui.surface.interaction.click.ClickHandler) =
        template(name) { click(handler) }
    fun node(symbol: Char, block: NodeBuilder.() -> Unit) {
        val config = checkNotNull(nodes.config) { "Перед node('$symbol') загрузите меню через fromConfig" }
        val base = config.node(symbol)
        iconsAt(config.pattern.positions(symbol)) {
            base.configure(this)
            block()
        }
    }
    fun iconAt(symbol: Char, block: NodeBuilder.() -> Unit) = node(symbol, block)
    fun icon(symbol: Char, builder: Consumer<NodeBuilder>) = node(symbol) { builder.accept(this) }
    internal fun checked(slot: Int): Int {
        require(slot in 0 until size) { "Слот $slot вне диапазона 0..${size - 1}" }
        return slot
    }
    fun editable(vararg slots: Int) {
        require(type in storage) { "Ввод предметов разрешён только в хранилищах" }
        for (slot in slots) { nodes.definitions.remove(checked(slot)); nodes.editable.add(slot) }
    }
    fun iconAt(slot: Int, node: GUINode) {
        nodes.editable.remove(checked(slot))
        nodes.definitions[slot] = node
    }
    fun iconAt(slot: Int, block: NodeBuilder.() -> Unit) = iconAt(slot, iconNode(block))
    fun iconAt(slot: Int, material: Material, block: NodeBuilder.() -> Unit) = iconAt(slot) { type(material); block() }
    fun iconAt(slot: Int, template: GUINode, block: NodeBuilder.() -> Unit) = iconAt(slot) { template.configure(this); block() }
    fun icon(slot: Int, builder: Consumer<NodeBuilder>) = iconAt(slot) { builder.accept(this) }
    fun iconsAt(slots: Iterable<Int>, node: GUINode) = slots.forEach { iconAt(it, node) }
    fun iconsAt(slots: Iterable<Int>, block: NodeBuilder.() -> Unit) = iconsAt(slots, iconNode(block))
    fun iconsAt(vararg slots: Int, block: NodeBuilder.() -> Unit) = iconsAt(slots.asIterable(), block)
    fun fill(block: NodeBuilder.() -> Unit) = iconsAt(0 until size, block)
    fun fillEmpty(block: NodeBuilder.() -> Unit) = iconsAt((0 until size).filter { it !in nodes.definitions && it !in nodes.editable }, block)
    fun row(index: Int, block: NodeBuilder.() -> Unit) = iconsAt(index * width until (index + 1) * width, block)
    fun column(index: Int, block: NodeBuilder.() -> Unit) {
        require(index in 0 until width) { "Нет колонки $index" }
        iconsAt(index until size step width, block)
    }
    fun border(block: NodeBuilder.() -> Unit) = iconsAt((0 until size).filter {
        it < width || it >= size - width || it % width == 0 || it % width == width - 1
    }, block)
    fun backButton(slot: Int) = iconAt(slot, Material.ARROW) {
        name("<#FF6600>Назад")
        onClick { back() }
    }

    private fun displayTitle(value: Component) {
        if (shownTitle == value) return
        player.openInventory.setTitle(titleSerializer.serialize(value))
        shownTitle = value
    }
    internal fun prepareClose() {
        refund(nodes.editable)
        if (type !in storage) nodes.definitions.keys.forEach { view?.setItem(it, null) }
    }
    internal fun refund(slots: Collection<Int>) {
        val inv = view ?: return
        for (slot in slots) {
            if (slot !in 0 until inv.size || nodes.snapshot.contains(slot)) continue
            val item = inv.getItem(slot) ?: continue
            inv.setItem(slot, null)
            player.inventory.addItem(item).values.forEach { player.world.dropItemNaturally(player.location, it) }
        }
    }
    internal fun render() {
        revision++
        val oldEditable = nodes.editable.toList()
        nodes.reset()
        caption = { type.defaultTitle() }
        titleFrames = null
        try { define() } catch (e: Exception) {
            nodes.editable.clear()
            nodes.editable.addAll(oldEditable)
            throw e
        }
        val title = caption().resolve(player)
        val replace = view?.size != size
        refund(if (replace) oldEditable else oldEditable.filterNot(nodes.editable::contains))
        if (replace) {
            transitioning = true
            try {
                view = InventoryFactory.open(this, type, size, title)
                shownTitle = title
                nodes.snapshot.clear()
            } finally { transitioning = false }
        } else displayTitle(title)
        for (slot in 0 until size) {
            if (slot in nodes.definitions) refresh(slot) else context.write(slot, null)
        }
        titleFrames?.let { animate(-1, it.build { frame -> frame().resolve(player) }, ::displayTitle) }
    }
    private val context = RenderContext(this)
    private val renderer = GUIRenderer(context)
    internal fun refresh(slot: Int) = renderer.refresh(slot)
    internal fun <T> animate(slot: Int, animation: GUIAnimation<T>, show: (T) -> Unit) {
        nodes.animations[slot] = animation
        val scheduler = manager.scheduler
        var last = scheduler.tick
        animation.changed = {
            nodes.tasks.remove(slot)?.cancel()
            if (!animation.active) animation.freeze((scheduler.tick - last).toInt())
            else {
                last = scheduler.tick
                animation.advance(0, show)
                nodes.tasks[slot] = scheduler.Job(this, animation.wait.coerceAtLeast(1)) {
                    val elapsed = (scheduler.tick - last).toInt()
                    last = scheduler.tick
                    animation.advance(elapsed, show)
                    if (nodes.animations[slot] === animation) {
                        if (animation.active) nodes.tasks[slot]?.period = animation.wait.coerceAtLeast(1)
                        else nodes.tasks.remove(slot)?.cancel()
                    }
                }
            }
        }
        animation.changed()
    }
    internal open fun detach() {
        revision++
        nodes.reset()
        nodes.snapshot.clear()
        caption = { Component.empty() }
        titleFrames = null
        shownTitle = null
        view = null
        viewer = null
    }
    private companion object {
        val titleSerializer = LegacyComponentSerializer.builder().character('§').hexColors()
            .useUnusualXRepeatedCharacterHexFormat().build()
        val storage = setOf(InventoryType.CHEST, InventoryType.HOPPER, InventoryType.DROPPER,
            InventoryType.DISPENSER, InventoryType.BARREL, InventoryType.SHULKER_BOX)
    }
}
