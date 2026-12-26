package su.funtime.agui.surface.pattern

class GUIPattern internal constructor(private val slots: Map<Char, List<Int>>) {
    fun pos(key: Char) = positions(key).first()
    fun positions(key: Char) = requireNotNull(slots[key]) { "В шаблоне нет символа '$key'" }
    fun positions(vararg keys: Char) = keys.distinct().flatMap { positions(it) }.sorted()
}
