package su.funtime.agui.surface.pattern

data class PatternPosition(val row: Int, val column: Int) {
    @JvmOverloads fun slot(width: Int = 9): Int {
        require(row >= 0 && column in 0 until width) { "Недопустимая позиция $row, $column" }
        return row * width + column
    }
}
