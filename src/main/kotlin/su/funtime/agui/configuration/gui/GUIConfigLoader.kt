package su.funtime.agui.configuration.gui

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import su.funtime.agui.surface.pattern.PatternParser
import java.io.File

object GUIConfigLoader {
    private val fields = setOf("material", "amount", "name", "lore", "glow", "allFlags", "unbreakable",
        "hideTooltip", "customModelData", "itemModel", "tooltipStyle", "rarity", "skullTexture")
    @JvmStatic fun load(file: File) = parse(file.readText(), file.nameWithoutExtension)
    @JvmStatic @JvmOverloads fun parse(json: String, fallback: String = ""): GUIConfigFile {
        val root = JsonParser.parseString(json).asJsonObject
        require(root.keySet().all { it in setOf("rows","title","pattern","metadata","nodes","templates") }) { "Неизвестное поле меню '$fallback'" }
        val rows = root["rows"]?.asInt ?: 0
        require(rows in 1..6) { "Нужно от 1 до 6 рядов" }
        val meta = root["metadata"]?.asJsonObject ?: JsonObject()
        val id = meta["menuId"]?.asString ?: fallback
        require(id.isNotBlank()) { "Нужно указать metadata.menuId" }
        val lines = requireNotNull(root["pattern"]) { "Не задан pattern" }.asJsonArray
        val pattern = PatternParser.parse(lines.joinToString("\n") { it.asString }, rows)
        val templates = root["templates"]?.asJsonObject?.entrySet().orEmpty().associate { (name, value) ->
            require(name.isNotBlank() && value.isJsonObject) { "$id: неверный шаблон '$name'" }
            val style = value.asJsonObject
            require(fields.containsAll(style.keySet())) { "$id/$name: лишние поля ${style.keySet() - fields}" }
            name to style
        }
        val styles = requireNotNull(root["nodes"]) { "Не заданы nodes" }.asJsonObject.entrySet().associate { (key, value) ->
            require(key.length == 1) { "Нужен один символ: '$key'" }
            pattern.pos(key.first())
            val node = value.asJsonObject
            val template = node["template"]?.asString
            val style = if (template == null) JsonObject() else requireNotNull(templates[template]) {
                "$id/$key: неизвестный шаблон '$template'"
            }.deepCopy()
            require(template != null || !node.has("arguments")) { "$id/$key: arguments без template" }
            val args = node["arguments"]?.asJsonObject?.entrySet().orEmpty().associate { (name, arg) ->
                require(arg.isJsonPrimitive) { "$id/$key: '$name' должен быть строкой, числом или флагом" }
                name to arg.asString
            }
            for ((field, element) in node.entrySet()) {
                if (field == "template" || field == "arguments") continue
                require(field in fields) { "$id/$key: неизвестное поле '$field'" }
                style.add(field, element)
            }
            key.first() to ConfigStyle("$id/$key", style, args, template)
        }
        return GUIConfigFile(id, root["title"]?.asString.orEmpty(), rows, pattern, styles, meta, templates)
    }
    internal fun directory(dir: File) = compile(readFiles(dir))
    internal fun readFiles(dir: File): Map<File, String> =
        dir.walkTopDown().filter { it.isFile && it.extension == "json" }.associateWith { it.readText() }
    internal fun compile(files: Map<File, String>): Map<String, GUIConfigFile> {
        val result = mutableMapOf<String, GUIConfigFile>()
        files.forEach { (file, content) ->
            val config = try { parse(content, file.nameWithoutExtension) } catch (e: Exception) {
                throw IllegalArgumentException("Ошибка в $file: ${e.message}", e)
            }
            require(result.put(config.id, config) == null) { "Повторный menuId: ${config.id}" }
        }
        return result
    }
}
