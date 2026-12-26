package su.funtime.agui.configuration

import org.bukkit.configuration.ConfigurationSection

internal class PluginConfiguration(config: ConfigurationSection) {
    val historyLimit = config.getInt("history-limit", 32).coerceIn(1, 256)
    val diagnostics = config.getBoolean("diagnostics")
}
