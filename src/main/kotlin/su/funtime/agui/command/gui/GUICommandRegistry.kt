package su.funtime.agui.command.gui

import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import su.funtime.agui.surface.GUISurface
import java.util.function.Function

object GUICommandRegistry {
    @JvmStatic fun register(owner: JavaPlugin, name: String, permission: String?, factory: Function<Player, GUISurface>) {
        owner.registerCommand(name, io.papermc.paper.command.brigadier.BasicCommand { source, _ ->
            val player = source.sender as? Player ?: return@BasicCommand
            if (permission == null || player.hasPermission(permission)) factory.apply(player).open(player)
        })
    }
}
