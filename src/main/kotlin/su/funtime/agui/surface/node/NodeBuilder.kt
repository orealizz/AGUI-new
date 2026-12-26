package su.funtime.agui.surface.node

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.*
import org.bukkit.enchantments.Enchantment
import org.bukkit.event.inventory.ClickType
import org.bukkit.inventory.*
import org.bukkit.inventory.meta.SkullMeta
import su.funtime.agui.*
import su.funtime.agui.surface.animation.AnimationBuilder
import su.funtime.library.game.item.ItemBuilder
import su.funtime.library.game.item.ItemFactory
import su.funtime.library.pdc.PdcContainer
import java.util.*
import su.funtime.agui.surface.interaction.click.ClickHandler
import su.funtime.agui.surface.interaction.InteractionType
import kotlin.time.Duration
import java.util.function.Consumer
import java.util.function.Predicate

@GuiDsl
class LoreBuilder internal constructor(private val lines: MutableList<Component>) {
    fun line(value: Component) { lines.add(value) }
    fun line(value: String) = line(text(value))
    fun empty() = line(Component.space())
}

@GuiDsl
open class ItemStyle internal constructor(surface: GUISurface, slot: Int) : NodeContext(surface, slot) {
    private var source: ItemStack? = null
    private var material: Material? = null
    private var lines: MutableList<Component>? = null
    private var append = true
    private val edits = mutableListOf<ItemBuilder.() -> Unit>()
    private var simpleName: Component? = null
    private var customEdits = false
    fun type(value: Material) { material = value }
    fun item(template: su.funtime.library.game.item.ItemTemplate, vararg arguments: Pair<String, Any>) =
        item(template.create(*arguments))
    fun item(value: ItemStack) { source = value; material = null }
    fun edit(block: ItemBuilder.() -> Unit) { customEdits = true; edits.add(block) }
    fun amount(value: Int) = edit { amount(value) }
    private fun styled(value: Component) = value.resolve(player).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE)
    fun name(value: Component) {
        simpleName = value
        edits.add { name(styled(value)) }
    }
    fun name(value: String) = name(text(value))
    fun lore(values: List<Component>) { lines = values.toMutableList(); append = false }
    fun lore(vararg values: Component) = lore(values.toList())
    fun lore(vararg values: String) = lore(values.map { text(it) })
    fun lore(block: LoreBuilder.() -> Unit) { clearLore(); LoreBuilder(requireNotNull(lines)).block() }
    fun loreLine(value: Component) { (lines ?: mutableListOf<Component>().also { lines = it }).add(value) }
    fun loreLine(value: String) = loreLine(text(value))
    fun clearLore() = lore(emptyList())
    @JvmOverloads fun glow(value: Boolean = true) = edit { glint(value) }
    @JvmOverloads fun allFlags(value: Boolean = true) = edit {
        if (value) flags(*ItemFlag.values()) else removeFlags(*ItemFlag.values())
    }
    fun flag(vararg value: ItemFlag) = edit { flags(*value) }
    @JvmOverloads fun unbreakable(value: Boolean = true) = edit { unbreakable(value) }
    fun enchantment(value: Enchantment, level: Int) = edit { enchantment(value, level) }
    fun customModelData(value: Int) = edit { customModelData(value) }
    fun itemModel(value: NamespacedKey) = edit { itemModel(value) }
    fun tooltipStyle(value: NamespacedKey) = edit { tooltipStyle(value) }
    fun rarity(value: ItemRarity) = edit { rarity(value) }
    @JvmOverloads fun hideTooltip(value: Boolean = true) = edit { editMeta { setHideTooltip(value) } }
    fun pdc(block: PdcContainer.() -> Unit) = edit { pdc(block) }
    fun skullOwner(value: OfflinePlayer) = edit { meta<SkullMeta> { owningPlayer = value } }
    fun skullOwner(uuid: UUID) = skullOwner(Bukkit.getOfflinePlayer(uuid))
    fun skullTexture(value: String) = edit {
        val raw = if (value.startsWith("https://") || value.startsWith("http://")) {
            val url = java.net.URI(value)
            require(url.host == "textures.minecraft.net") { "Ожидается URL textures.minecraft.net" }
            Base64.getEncoder().encodeToString("""{"textures":{"SKIN":{"url":"$url"}}}""".toByteArray())
        } else value
        headTexture(raw)
    }
    fun fromConfig(config: GUIConfigFile, symbol: Char) = config.applyStyle(symbol, this)
    fun fromConfig(id: String, symbol: Char) = fromConfig(AdrenalinGUI.configMenu(id), symbol)
    fun template(config: GUIConfigFile, id: String, vararg arguments: Pair<String, Any>) =
        config.applyTemplate(id, mapOf(*arguments), this)
    internal fun build(base: ItemStack? = null): ItemStack {
        val stack = source ?: base
        if (stack == null && !customEdits) {
            val key = SimpleItemKey(material ?: Material.PAPER, simpleName?.let(::styled), lines?.map(::styled))
            return simpleItems.getOrPut(key) {
                ItemFactory.create(key.material) {
                    key.name?.let { name(it) }
                    key.lore?.let { lore(it) }
                }
            }.clone()
        }
        val changes: ItemBuilder.() -> Unit = {
            for (change in edits) change()
            lines?.let { values ->
                val formatted = values.map { styled(it) }
                editMeta { lore(if (append) lore().orEmpty() + formatted else formatted) }
            }
        }
        val type = material
        return when {
            stack == null -> ItemFactory.create(type ?: Material.PAPER, changes)
            type == null -> ItemFactory.create(stack, changes)
            else -> ItemFactory.create(stack, type, changes)
        }
    }
}

private data class SimpleItemKey(val material: Material, val name: Component?, val lore: List<Component>?)

private val simpleItems = object : LinkedHashMap<SimpleItemKey, ItemStack>(256, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<SimpleItemKey, ItemStack>) = size > 4096
}

typealias Handler = ClickContext.() -> Unit

class NodeBuilder internal constructor(surface: GUISurface, slot: Int) : ItemStyle(surface, slot) {
    internal var period = 0
    internal var cooldownNanos = 0L
    internal var visible: NodeContext.() -> Boolean = { true }
    internal var enabled: NodeContext.() -> Boolean = { true }
    internal var animation: AnimationBuilder<ItemStyle.() -> Unit>? = null
    internal val handlers = EnumMap<ClickType, Handler>(ClickType::class.java)
    internal var fallback: Handler? = null
    fun updateEvery(ticks: Int) { require(ticks > 0) { "Интервал должен быть положительным" }; period = ticks }
    fun cooldown(duration: Duration) {
        require(!duration.isNegative()) { "Отрицательный кулдаун" }
        cooldownNanos = duration.inWholeNanoseconds
    }
    fun cooldown(duration: java.time.Duration) { require(!duration.isNegative) { "Отрицательный кулдаун" }; cooldownNanos = duration.toNanos() }
    fun visibleWhen(test: Predicate<NodeContext>) = visibleIf { test.test(this) }
    fun enabledWhen(test: Predicate<NodeContext>) = enabledIf { test.test(this) }
    fun animate(configure: Consumer<AnimationBuilder<ItemStyle.() -> Unit>>) = animation { configure.accept(this) }
    fun visibleIf(block: NodeContext.() -> Boolean) { visible = block }
    fun enabledIf(block: NodeContext.() -> Boolean) { enabled = block }
    fun animation(block: AnimationBuilder<ItemStyle.() -> Unit>.() -> Unit) {
        animation = AnimationBuilder<ItemStyle.() -> Unit>().apply(block)
    }
    fun click(handler: ClickHandler) = onClick { handler.handle(this) }
    fun click(type: ClickType, handler: ClickHandler) = on(type) { handler.handle(this) }
    fun on(type: ClickType, block: Handler) { handlers[type] = block }
    fun onClick(block: Handler) { fallback = block }
    fun onLeftClick(block: Handler) = on(ClickType.LEFT, block)
    fun onRightClick(block: Handler) = on(ClickType.RIGHT, block)
    fun onShiftLeftClick(block: Handler) = on(ClickType.SHIFT_LEFT, block)
    fun onShiftRightClick(block: Handler) = on(ClickType.SHIFT_RIGHT, block)
    fun onMiddleClick(block: Handler) = on(ClickType.MIDDLE, block)
    fun onDrop(block: Handler) = on(ClickType.DROP, block)
    fun onControlDrop(block: Handler) = on(ClickType.CONTROL_DROP, block)
    fun onNumberKey(block: Handler) = on(ClickType.NUMBER_KEY, block)
    fun onSwapOffhand(block: Handler) = on(ClickType.SWAP_OFFHAND, block)
    fun onDoubleClick(block: Handler) = on(ClickType.DOUBLE_CLICK, block)
    internal fun handler(type: ClickType) = handlers[type] ?: if (InteractionType.of(type) != InteractionType.SPECIAL) fallback else null
}
