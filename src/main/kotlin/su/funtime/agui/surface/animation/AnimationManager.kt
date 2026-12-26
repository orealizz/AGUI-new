package su.funtime.agui.surface.animation

import su.funtime.agui.surface.GUISurface

internal class AnimationManager {
    private val queue = mutableMapOf<Long, MutableSet<Job>>()
    var tick = 0L
        private set
    var count = 0
        private set
    inner class Job(val menu: GUISurface, var period: Int, val run: () -> Unit) {
        private var due = tick + period
        private var cancelled = false
        init { enqueue(); count++ }
        private fun enqueue() { queue.getOrPut(due) { linkedSetOf() }.add(this) }
        fun cancel() {
            if (cancelled) return
            cancelled = true
            count--
            queue[due]?.let { it.remove(this); if (it.isEmpty()) queue.remove(due) }
        }
        fun execute() {
            if (cancelled) return
            if (!menu.isOpen) return cancel()
            try { run() } catch (e: Exception) {
                cancel()
                menu.owner.slF4JLogger.error("Ошибка обновления меню ${menu.javaClass.name}", e)
            }
            if (!cancelled) { due = tick + period; enqueue() }
        }
    }
    fun pulse() { queue.remove(++tick)?.forEach { it.execute() } }
}
