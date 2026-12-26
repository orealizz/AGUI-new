package su.funtime.agui.surface.page

internal class PageRegistry {
    private val entries = linkedMapOf<String, GUIPage>()
    fun add(page: GUIPage) {
        require(page.id.isNotBlank() && page.rows in 1..6 && page.id !in entries) {
            "Недопустимая или повторная страница '${page.id}'"
        }
        entries[page.id] = page
    }
    fun clear() = entries.clear()
    operator fun contains(id: String) = id in entries
    fun select(id: String) = entries[id] ?: entries["main"] ?: requireNotNull(entries.values.firstOrNull()) { "Не заданы страницы" }
}
