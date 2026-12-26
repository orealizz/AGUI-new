package su.funtime.agui.configuration.gui

import com.google.gson.JsonObject
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemRarity
import su.funtime.agui.surface.node.ItemStyle
import su.funtime.agui.text

internal class ConfigStyle(
    private val label: String, raw: JsonObject, arguments: Map<String, Any>, val templateName: String?
) {
    private val args = arguments.toMap()
    val arguments: Map<String, String> = java.util.Map.copyOf(args.mapValues { it.value.toString() })
    private fun argument(key: String) = requireNotNull(args[key]) { "$label: не указан аргумент '$key'" }
    private fun scalar(key: String) = rawValue[key]?.asString?.let { value ->
        variable.replace(value) { argument(it.groupValues[1]).toString() }
    }
    private val rawValue = raw
    private val material = scalar("material")?.let { value ->
        requireNotNull(Material.getMaterial(value.uppercase())?.takeUnless { it == Material.AIR }) {
            "$label: неизвестный предмет '$value'"
        }
    }
    private val amount = scalar("amount")?.let { value ->
        requireNotNull(value.toIntOrNull()?.takeIf { it in 1..99 }) { "$label: неверное количество '$value'" }
    }
    private val model = scalar("customModelData")?.let { requireNotNull(it.toIntOrNull()) { "$label: неверный customModelData" } }
    private val rarity = scalar("rarity")?.let { ItemRarity.valueOf(it.uppercase()) }
    private fun key(field: String) = scalar(field)?.let { requireNotNull(NamespacedKey.fromString(it)) { "$label: неверный $field" } }
    private val itemModel = key("itemModel")
    private val tooltip = key("tooltipStyle")
    private val texture = scalar("skullTexture")
    private fun flag(field: String) = scalar(field)?.let { requireNotNull(it.toBooleanStrictOrNull()) { "$label: ожидается true или false в $field" } }
    private val glow = flag("glow")
    private val flags = flag("allFlags")
    private val unbreakable = flag("unbreakable")
    private val hide = flag("hideTooltip")
    private val name = raw["name"]?.asString
    private val lore = raw["lore"]?.asJsonArray?.map { it.asString }
    init {
        for (line in listOfNotNull(name) + lore.orEmpty()) {
            variable.findAll(line).forEach { argument(it.groupValues[1]) }
        }
    }
    private fun render(value: String): Component {
        val formatted = text(value)
        if ('$' !in value) return formatted
        return formatted.replaceText { builder ->
            builder.match(variable.toPattern()).replacement { match, _ ->
                when (val arg = argument(match.group(1))) {
                    is Component -> arg
                    else -> Component.text(arg.toString())
                }
            }
        }
    }
    fun applyTo(target: ItemStyle) {
        material?.let(target::type)
        amount?.let(target::amount)
        name?.let { target.name(render(it)) }
        lore?.let { target.lore(it.map(::render)) }
        glow?.let(target::glow)
        if (flags == true) target.allFlags()
        unbreakable?.let(target::unbreakable)
        hide?.let(target::hideTooltip)
        model?.let(target::customModelData)
        itemModel?.let(target::itemModel)
        tooltip?.let(target::tooltipStyle)
        rarity?.let(target::rarity)
        texture?.let(target::skullTexture)
    }
    private companion object {
        val variable = Regex("""[$]([a-zA-Z_][a-zA-Z0-9_]*)""")
    }
}
