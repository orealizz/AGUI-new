package su.funtime.agui.surface.pattern

object PatternParser {
    private val cache = object : LinkedHashMap<String, GUIPattern>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, GUIPattern>) = size > 512
    }
    @Synchronized fun parse(source: String, rows: Int, width: Int = 9): GUIPattern {
        val key = "$rows,$width:$source"
        return cache.getOrPut(key) {
            val lines = source.lines()
            require(lines.size == rows) { "Ожидается $rows рядов, получено ${lines.size}" }
            val slots = mutableMapOf<Char, MutableList<Int>>()
            lines.forEachIndexed { row, line ->
                require(line.length == width) { "Ряд ${row + 1}: нужно $width символов, получено ${line.length}" }
                line.forEachIndexed { column, char -> slots.getOrPut(char) { mutableListOf() }.add(PatternPosition(row, column).slot(width)) }
            }
            GUIPattern(slots.mapValues { java.util.List.copyOf(it.value) })
        }
    }
}
