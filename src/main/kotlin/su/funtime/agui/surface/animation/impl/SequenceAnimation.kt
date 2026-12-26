package su.funtime.agui.surface.animation.impl

import su.funtime.agui.surface.animation.AnimationFrame

internal class SequenceAnimation<T>(input: List<AnimationFrame<T>>, reversed: Boolean, bounce: Boolean) {
    val frames = input.toMutableList().apply {
        if (reversed) reverse()
        if (bounce) for (i in size - 2 downTo 1) add(this[i])
    }
}
