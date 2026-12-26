package su.funtime.agui.surface

import org.bukkit.plugin.Plugin
import su.funtime.agui.State
import su.funtime.agui.surface.page.*

open class MultiGUISurface(rows: Int, owner: Plugin) : GUISurface(rows, owner) {
    private val pages = PageRegistry()
    val pageBuilder = PageBuilder(this)
    private val history = ArrayDeque<String>()
    private val values = mutableMapOf<Pair<String, String>, State<*>>()
    var currentPage = ""
        private set
    override val pageKey get() = currentPage
    @JvmOverloads fun page(id: String, rows: Int = this.rows, block: () -> Unit) {
        pages.add(GUIPage(id, rows, block))
    }
    @Suppress("UNCHECKED_CAST")
    fun <T> pageState(key: String, value: T) = values.getOrPut(currentPage to key) { State(value) } as State<T>
    fun hasPage(id: String) = id in pages
    fun openPage(id: String) = manager.change(this) {
        require(hasPage(id)) { "Страница '$id' не найдена" }
        if (currentPage != id) {
            history.addLast(currentPage)
            if (history.size > manager.limit) history.removeFirst()
            currentPage = id
            render()
        }
    }
    override fun back() {
        if (history.isEmpty()) return super.back()
        manager.change(this) { currentPage = history.removeLast(); render() }
    }
    fun updatePage(id: String) {
        require(hasPage(id)) { "Страница '$id' не найдена" }
        if (currentPage == id) update()
    }
    override fun define() {
        pages.clear()
        size = rows * 9
        onUpdateNodes()
        val page = pages.select(currentPage)
        currentPage = page.id
        size = page.rows * 9
        page.render()
    }
    override fun detach() { pages.clear(); super.detach() }
}
