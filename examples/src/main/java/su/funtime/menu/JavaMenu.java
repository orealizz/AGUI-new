package su.funtime.menu;

import org.bukkit.Material;
import su.funtime.agui.Menus;
import su.funtime.agui.AdrenalinGUI;
import java.util.Map;
import org.bukkit.plugin.Plugin;
import su.funtime.agui.surface.SingleGUISurface;

public final class JavaMenu extends SingleGUISurface {
    public JavaMenu(Plugin plugin) { super(3, plugin); }
    @Override public void onUpdateNodes() {
        title("<gold>Java API");
        var config = AdrenalinGUI.configMenu("testers");
        iconAt(10, config.template("warp", Map.of("warpName", "Шахта")));
        icon(16, node -> {
            node.type(Material.CHEST);
            node.animate(animation -> {
                animation.interval(10);
                Menus.frame(animation, frame -> frame.type(Material.CHEST));
                Menus.frame(animation, frame -> frame.type(Material.ENDER_CHEST));
                animation.repeatForever();
            });
        });
        icon(13, node -> {
            node.type(Material.BARRIER);
            node.name("<red>Закрыть");
            node.click(context -> context.close());
        });
    }
}
