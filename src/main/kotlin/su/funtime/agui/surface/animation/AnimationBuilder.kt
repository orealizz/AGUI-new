package su.funtime.agui.surface.animation

import su.funtime.agui.GuiDsl

@GuiDsl
class AnimationBuilder<T> {
    private val frames = mutableListOf<Pair<Int?, T>>()
    private var interval = 1
    private var delay = 0
    private var cycles = 1
    private var reversed = false
    private var bounce = false
    private var complete: () -> Unit = {}
    fun interval(ticks: Int) { require(ticks > 0) { "Интервал должен быть положительным" }; interval = ticks }
    fun delay(ticks: Int) { require(ticks >= 0) { "Отрицательная задержка" }; delay = ticks }
    fun frame(value: T) { frames.add(null to value) }
    fun frame(duration: Int, value: T) {
        require(duration > 0) { "Длительность кадра должна быть положительной" }
        frames.add(duration to value)
    }
    fun repeat(count: Int) { require(count > 0) { "Нужно хотя бы одно повторение" }; cycles = count }
    fun repeatForever() { cycles = -1 }
    fun reverse() { reversed = true }
    fun pingPong() { bounce = true }
    fun whenComplete(action: Runnable) { complete = action::run }
    fun onComplete(block: () -> Unit) { complete = block }
    internal fun <R> build(map: (T) -> R): GUIAnimation<R> {
        require(frames.isNotEmpty()) { "Нет кадров анимации" }
        val ordered = frames.map { AnimationFrame(map(it.second), it.first ?: interval) }
        val sequence = su.funtime.agui.surface.animation.impl.SequenceAnimation(ordered, reversed, bounce)
        return GUIAnimation(sequence.frames, delay, cycles, complete)
    }
}
