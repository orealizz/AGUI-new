package su.funtime.agui.surface.page

import su.funtime.agui.surface.MultiGUISurface
import java.util.function.Consumer

class PageBuilder(private val menu: MultiGUISurface) {
    @JvmOverloads fun add(id: String, rows: Int = menu.rows, body: Consumer<MultiGUISurface>): PageBuilder {
        menu.page(id, rows) { body.accept(menu) }
        return this
    }
}
