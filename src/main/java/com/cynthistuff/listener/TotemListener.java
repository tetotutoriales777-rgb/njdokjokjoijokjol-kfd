package com.cynthistuff.listener;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.util.Messages;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityResurrectEvent;

public final class TotemListener implements Listener {

    private final CynthiStuff plugin;

    public TotemListener(CynthiStuff plugin) {
        this.plugin = plugin;
    }

    // El evento llega cancelado cuando no hay totem, por eso ignoreCancelled.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResurrect(EntityResurrectEvent event) {
        if (!(event.getEntity() instanceof Player player) || !plugin.featureEnabled("mensajes-totem")) {
            return;
        }
        String text = plugin.getConfig()
                .getString("totem.mensaje", "¡{player} ha activado un Tótem de la Inmortalidad!")
                .replace("{player}", player.getName());
        if (plugin.getConfig().getBoolean("totem.usar-prefijo", false)) {
            plugin.getServer().broadcast(plugin.messages().prefixed(text));
        } else {
            plugin.getServer().broadcast(Messages.color(text));
        }
    }
}
