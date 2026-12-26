package su.funtime.agui.surface.pattern

class PatternBuilder @JvmOverloads constructor(private val rows: Int, private val width: Int = 9) {
    private val lines = mutableListOf<String>()
    fun row(line: String) = apply { lines.add(line) }
    fun build() = PatternParser.parse(lines.joinToString("\n"), rows, width)
}
