package com.cynthistuff.listener;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.data.PlayerData;
import com.cynthistuff.data.PlayerDataStore;
import com.cynthistuff.util.Messages;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class JoinListener implements Listener {

    private final CynthiStuff plugin;
    private final PlayerDataStore store;

    public JoinListener(CynthiStuff plugin, PlayerDataStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    /** Texto (con codigos &) que se mostrara cuando entre este jugador. */
    public static String format(CynthiStuff plugin, PlayerData data, String playerName) {
        String fallback = plugin.getConfig().getString("entrada.predeterminado", "&e{player} ha entrado.");
        String custom = data.joinEnabled() ? data.joinMessage() : null;
        if (custom == null) {
            return fallback.replace("{player}", playerName);
        }
        if (!custom.contains("{player}") && plugin.getConfig().getBoolean("entrada.exigir-nombre", true)) {
            custom = "&7{player}: &r" + custom;
        }
        return custom.replace("{player}", playerName);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = store.get(player.getUniqueId());
        // Si otro plugin ha ocultado el mensaje (p. ej. vanish), se respeta.
        if (plugin.featureEnabled("mensajes-entrada") && event.joinMessage() != null) {
            event.joinMessage(Messages.color(format(plugin, data, player.getName())));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        store.unload(event.getPlayer().getUniqueId());
    }
}
