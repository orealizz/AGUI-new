package su.funtime.menu

import io.papermc.paper.chat.ChatRenderer
import io.papermc.paper.event.player.AsyncChatEvent
import net.kyori.adventure.chat.SignedMessage
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.inventory.*
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryView
import su.funtime.agui.*
import java.lang.reflect.Proxy
import java.util.UUID
import su.funtime.library.extension.toPlain


internal class ServerCheck(private val plugin: FunMenu) {
    private val id = UUID.randomUUID()
    private var top: Inventory = Bukkit.createInventory(null, 9)
    private fun <T> fake(type: Class<T>, call: (String, Array<out Any?>?) -> Any?): T =
        type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { proxy, method, args ->
            when (method.name) {
                "equals" -> proxy === args?.first()
                "hashCode" -> System.identityHashCode(proxy)
                "toString" -> "Test${type.simpleName}"
                else -> call(method.name, args)
            }
        })
    private val player: Player by lazy {
        fake(Player::class.java) { name, args -> when (name) {
            "getUniqueId" -> id
            "getName" -> "GuiTest"
            "getPing" -> 42
            "isOnline", "hasPermission" -> true
            "getOpenInventory" -> view
            "openInventory" -> { top = args?.first() as Inventory; view }
            else -> null
        } }
    }
    private val view: InventoryView by lazy {
        fake(InventoryView::class.java) { name, args -> when (name) {
            "getPlayer" -> player
            "getTopInventory", "getInventory" -> top
            "getType" -> top.type
            "convertSlot" -> args?.first()
            else -> null
        } }
    }
    private fun click(slot: Int, click: ClickType) {
        val event = InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, slot, click, InventoryAction.PICKUP_ALL)
        Bukkit.getPluginManager().callEvent(event)
        check(event.isCancelled) { "Клик не отменён" }
    }
    fun run() {
        try {
            val warps = mutableListOf<String>()
            val config = GUIConfigLoader.parse("""
                {"rows":1,"pattern":["ABAX....."],"metadata":{"menuId":"test-warps"},
                 "nodes":{"A":{"template":"warp","arguments":{"warpName":"Шахта"}},
                          "B":{"template":"warp","arguments":{"warpName":"Рынок"}},
                          "X":{"material":"STONE"}},
                 "templates":{"warp":{"material":"MINECART","name":"${'$'}warpName"}}}
            """.trimIndent())
            val group = config.create(plugin) {
                node('B') { glow() }
                template("warp") {
                    onClick {
                        check(templateName == "warp")
                        warps.add(arg("warpName"))
                    }
                }
            }
            group.open(player)
            click(0, ClickType.LEFT)
            click(1, ClickType.RIGHT)
            click(3, ClickType.LEFT)
            group.updateNode(2)
            click(2, ClickType.LEFT)
            group.update()
            click(1, ClickType.LEFT)
            check(warps == listOf("Шахта", "Рынок", "Шахта", "Рынок"))
            group.dispose()
            val clicked = mutableListOf<Int>()
            val configured = menu(plugin, 3) {
                fromConfig("testers") {
                    node('A') {
                        type(Material.DIAMOND)
                        name("Точка $slot")
                        amount(2)
                        onClick { clicked.add(slot) }
                    }
                }
            }
            configured.open(player)
            check(top.getItem(9)?.type == Material.CHEST)
            for (slot in 10..16) {
                val item = checkNotNull(top.getItem(slot))
                check(item.type == Material.DIAMOND && item.amount == 2)
                check(item.itemMeta.customName()?.toPlain() == "Точка $slot")
                check(item.itemMeta.lore()?.single()?.toPlain() == "Нажмите, чтобы телепортироваться.")
            }
            click(10, ClickType.LEFT)
            configured.updateNode(16)
            click(16, ClickType.RIGHT)
            configured.update()
            click(10, ClickType.RIGHT)
            check(clicked == listOf(10, 16, 10))
            configured.dispose()
            val main = MainMenu(plugin)
            main.open(player)
            check(top.getItem(10)?.type == Material.CHEST)
            TemplateMenu(plugin).open(player)
            check(top.getItem(11)?.type == Material.MINECART)
            check(top.getItem(15)?.type == Material.MINECART)
            check(top.getItem(11)?.itemMeta?.customName()?.toPlain() == "Зачаровалка")
            check(top.getItem(12)?.itemMeta?.customName()?.toPlain() == "Шахта")
            check(top.getItem(14)?.itemMeta?.customName()?.toPlain() == "Рынок")
            val help = HelpMenu(plugin)
            help.open(player)
            help.openPage("economy")
            check(top.size == 36)
            help.back()
            check(top.size == 27 && help.currentPage == "main")
            help.back()
            check(AdrenalinGUI.getSurface(player) is TemplateMenu)
            AdrenalinGUI.getSurface(player)?.back()
            check(AdrenalinGUI.getSurface(player) === main)
            AnimatedMenu(plugin).open(player)
            check(top.getItem(11)?.type == Material.CHEST)
            DynamicMenu(plugin).open(player)
            InputMenu(plugin).open(player)
            JavaMenu(plugin).open(player)
            var counter = 0
            val menu = menu(plugin, 3) {
                iconAt(13, Material.DIAMOND) {
                    onClick { counter += 10 }
                    onLeftClick { counter++ }
                }
            }
            menu.open(player)
            click(13, ClickType.LEFT)
            click(13, ClickType.DROP)
            check(counter == 1)
            menu.update()
            click(13, ClickType.RIGHT)
            check(counter == 11)
            menu.dispose()
            check(!AdrenalinGUI.hasSurface(player))

        } finally { AdrenalinGUI.close(player) }
        val animated = AnimatedMenu(plugin)
        animated.open(player)
        after(6) {
            check(top.getItem(11)?.type == Material.ENDER_CHEST) { "Не сменился кадр" }
            animated.animation(11)?.restart()
            check(top.getItem(11)?.type == Material.CHEST)
            val input = InputMenu(plugin)
            input.open(player)
            click(13, ClickType.LEFT)
            after(2) {
                check(!AdrenalinGUI.hasSurface(player))
                val line = Component.text("17")
                val event = AsyncChatEvent(false, player, mutableSetOf(), ChatRenderer.defaultRenderer(),
                    line, line, SignedMessage.system("17", line))
                Bukkit.getPluginManager().callEvent(event)
                check(event.isCancelled) { "Сообщение вышло из сессии ввода" }
                after(2) {
                    check(AdrenalinGUI.getSurface(player) === input)
                    check(top.getItem(13)?.itemMeta?.customName()?.toPlain() == "Количество: 17")
                    input.dispose()
                    plugin.getSLF4JLogger().info("Проверка GUI завершена успешно")
                }
            }
        }
    }
    private fun after(ticks: Long, action: () -> Unit) {
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            try { action() } catch (e: Exception) { AdrenalinGUI.close(player); throw e }
        }, ticks)
    }
}
