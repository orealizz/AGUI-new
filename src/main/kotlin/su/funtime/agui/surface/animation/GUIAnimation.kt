package su.funtime.agui.surface.animation

class GUIAnimation<T> internal constructor(
    private val frames: List<AnimationFrame<T>>, private val delay: Int,
    private val cycles: Int, private val complete: () -> Unit
) {
    private var index = -1
    private var remaining = cycles
    internal var wait = delay
        private set
    private var paused = false
    private var stopped = false
    internal var changed: () -> Unit = {}
    fun pause() { if (active) { paused = true; changed() } }
    fun resume() { if (paused) { paused = false; changed() } }
    fun stop() { stopped = true; changed() }
    fun restart() {
        index = -1
        remaining = cycles
        wait = delay
        stopped = false
        paused = false
        changed()
    }
    internal fun freeze(elapsed: Int) { if (paused && !stopped) wait = (wait - elapsed).coerceAtLeast(1) }
    internal val active get() = !paused && !stopped
    internal fun advance(elapsed: Int, display: (T) -> Unit) {
        if (!active) return
        wait -= elapsed
        if (wait > 0) return
        if (++index == frames.size) {
            if (remaining > 0 && --remaining == 0) {
                stopped = true
                complete()
                return
            }
            index = 0
        }
        val frame = frames[index]
        wait = frame.ticks
        display(frame.value)
    }
}
