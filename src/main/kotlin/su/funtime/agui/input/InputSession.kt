package su.funtime.agui.input

import net.kyori.adventure.text.Component
import su.funtime.agui.*
import kotlin.time.Duration
import kotlin.time.toKotlinDuration
import kotlin.time.Duration.Companion.seconds

@GuiDsl
class InputSession<T : Any> internal constructor(internal val menu: GUISurface, private val parse: (String) -> T?) {
    val player get() = menu.player
    fun reopen() = menu.reopen()
    internal var prompt = text("<#FF6600>[i] <#FFFFE6>Введите значение в чат")
    internal var duration = 30.seconds
    internal var started = 0L
    private var words = setOf("отмена", "cancel")
    private var valid: (T) -> Boolean = { true }
    private var submit: (T) -> Unit = {}
    private var cancel: () -> Unit = {}
    private var expired: () -> Unit = {}
    fun message(value: Component) { prompt = value }
    fun message(value: String) = message(text(value))
    fun timeout(value: java.time.Duration) = timeout(value.toKotlinDuration())
    fun acceptIf(test: java.util.function.Predicate<T>) = validate { test.test(it) }
    fun submitTo(action: java.util.function.Consumer<T>) = onSubmit { action.accept(it) }
    fun whenCancelled(action: Runnable) = onCancel { action.run() }
    fun whenExpired(action: Runnable) = onTimeout { action.run() }
    fun timeout(value: Duration) {
        require(value.isPositive() && value.isFinite()) { "Нужен конечный положительный таймаут" }
        duration = value
    }
    fun cancelWords(vararg values: String) { words = values.map { it.lowercase() }.toSet() }
    fun validate(block: (T) -> Boolean) { valid = block }
    fun onSubmit(block: (T) -> Unit) { submit = block }
    fun onCancel(block: () -> Unit) { cancel = block }
    fun onTimeout(block: () -> Unit) { expired = block }
    internal fun finish(raw: String?) {
        if (raw == null) return expired()
        if (raw.trim().lowercase() in words) return cancel()
        val value = parse(raw)
        if (value != null && valid(value)) submit(value) else cancel()
    }
}
