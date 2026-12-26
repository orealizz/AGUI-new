package su.funtime.menu

import org.bukkit.Material
import su.funtime.agui.*

import kotlin.time.Duration.Companion.seconds

class InputMenu(plugin: FunMenu) : SingleGUISurface(3, plugin) {
    private var quantity by state(1)
    override fun onUpdateNodes() {
        title { !"Количество" }
        iconAt(13, Material.NAME_TAG) {
            name("<gold>Количество: $quantity")
            onClick {
                requestInt {
                    message(!"<#FF6600>[i] <#FFFFE6>Введите число или «стоп»")
                    cancelWords("стоп")
                    timeout(30.seconds)
                    validate { it > 0 }
                    onSubmit { quantity = it; reopen() }
                    onCancel { reopen() }
                    onTimeout { player.sendMessage(!"<#FFFF00>[⚠] <#FFFFE6>Время истекло") }
                }
            }
        }
        backButton(22)
    }
}
