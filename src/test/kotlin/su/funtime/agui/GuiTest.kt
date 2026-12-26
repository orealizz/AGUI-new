package su.funtime.agui

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.bukkit.event.inventory.ClickType
import su.funtime.agui.surface.animation.AnimationBuilder
import su.funtime.agui.surface.interaction.InteractionType
import su.funtime.agui.surface.page.*
import su.funtime.agui.surface.pattern.PatternParser
import java.io.File

class GuiTest {
    @Test fun strictPattern() {
        val p = PatternParser.parse("XaX......", 1)
        assertSame(p, PatternParser.parse("XaX......", 1))
        assertEquals(listOf(0, 2), p.positions('X'))
        assertEquals(listOf(0, 1, 2), p.positions('a','X'))
        assertThrows(IllegalArgumentException::class.java) { p.pos('A') }
        assertThrows(IllegalArgumentException::class.java) { PatternParser.parse("XXXXXXX", 1) }
        assertThrows(IllegalArgumentException::class.java) { PatternParser.parse("XXXXXXXXX", 2) }
    }
    @Test fun config() {
        val file = File("src/main/resources/menus/example.json")
        val config = GUIConfigLoader.load(file)
        assertEquals("testers", config.id)
        assertEquals(11, config.pattern.positions('X').size)
        assertThrows(IllegalArgumentException::class.java) {
            GUIConfigLoader.parse(file.readText().replace("\"material\"", "\"command\""))
        }
    }
    @Test fun templates() {
        val raw = File("src/main/resources/menus/example.json").readText()
        val config = GUIConfigLoader.parse(raw)
        config.template("warp", "warpName" to "Шахта")
        assertThrows(IllegalArgumentException::class.java) { config.template("warp") }
        assertThrows(IllegalArgumentException::class.java) { config.template("unknown") }
        assertThrows(IllegalArgumentException::class.java) {
            GUIConfigLoader.parse(raw.replace("\"warpName\"", "\"wrong\""))
        }
        assertThrows(IllegalArgumentException::class.java) {
            GUIConfigLoader.parse(raw.replace("\"template\": \"warp\"", "\"template\": \"missing\""))
        }
    }
    @Test fun navigation() {
        val pages = PageRegistry()
        pages.add(GUIPage("other", 2) {})
        pages.add(GUIPage("main", 3) {})
        assertEquals("main", pages.select("").id)
        assertEquals(2, pages.select("other").rows)
        assertThrows(IllegalArgumentException::class.java) { pages.add(GUIPage("main", 2) {}) }
    }
    @Test fun animation() {
        var completed = 0
        val frames = mutableListOf<Int>()
        val animation = AnimationBuilder<Int>().apply {
            delay(1); frame(1); frame(2); frame(2, 3); reverse(); pingPong()
            onComplete { completed++ }
        }.build { it }
        animation.advance(0) { frames.add(it) }
        animation.pause()
        animation.advance(1) { frames.add(it) }
        assertTrue(frames.isEmpty())
        animation.resume()
        repeat(8) { animation.advance(1) { frames.add(it) } }
        assertEquals(listOf(3, 2, 1, 2), frames)
        assertEquals(1, completed)
        animation.restart()
        assertTrue(animation.active)
        animation.stop()
        assertFalse(animation.active)
    }
    @Test fun clicks() {
        assertEquals(InteractionType.PRIMARY, InteractionType.of(ClickType.LEFT))
        assertEquals(InteractionType.SHIFT, InteractionType.of(ClickType.SHIFT_RIGHT))
        for (type in listOf(ClickType.DROP, ClickType.DOUBLE_CLICK, ClickType.NUMBER_KEY, ClickType.SWAP_OFFHAND))
            assertEquals(InteractionType.SPECIAL, InteractionType.of(type))
    }
}
