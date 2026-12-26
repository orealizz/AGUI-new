package su.funtime.agui.surface.page

data class GUIPage(val id: String, val rows: Int, val render: () -> Unit)
