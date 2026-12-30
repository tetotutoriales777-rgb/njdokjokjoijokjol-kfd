package com.cynthistuff.command;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.data.PlayerData;
import com.cynthistuff.data.PlayerDataStore;
import com.cynthistuff.listener.JoinListener;
import com.cynthistuff.util.Messages;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class JoinMsgCommand implements TabExecutor {

    private final CynthiStuff plugin;
    private final PlayerDataStore store;

    public JoinMsgCommand(CynthiStuff plugin, PlayerDataStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Messages messages = plugin.messages();
        if (!(sender instanceof Player player)) {
            messages.send(sender, "solo-jugadores");
            return true;
        }
        if (!plugin.featureEnabled("mensajes-entrada")) {
            messages.send(sender, "funcion-desactivada");
            return true;
        }
        PlayerData data = store.get(player.getUniqueId());
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "" -> {
                String state = data.joinEnabled() ? "&aactivado" : "&cdesactivado";
                messages.send(player, "join-estado", "{estado}", state,
                        "{mensaje}", JoinListener.format(plugin, data, player.getName()));
                messages.send(player, "join-ayuda");
            }
            case "set" -> {
                String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).strip();
                int max = plugin.getConfig().getInt("entrada.longitud-maxima", 120);
                // Se comprueba el texto visible: "&a" a secas cuenta como vacio.
                if (PlainTextComponentSerializer.plainText().serialize(Messages.color(text)).isBlank()) {
                    messages.send(player, "join-vacio");
                } else if (text.length() > max) {
                    messages.send(player, "join-largo", "{max}", String.valueOf(max));
                } else {
                    data.setJoinMessage(text);
                    data.setJoinEnabled(true);
                    store.save(data);
                    messages.send(player, "join-guardado",
                            "{mensaje}", JoinListener.format(plugin, data, player.getName()));
                }
            }
            case "reset" -> {
                data.setJoinMessage(null);
                data.setJoinEnabled(true);
                store.save(data);
                messages.send(player, "join-restablecido");
            }
            case "toggle" -> {
                data.setJoinEnabled(!data.joinEnabled());
                store.save(data);
                messages.send(player, data.joinEnabled() ? "join-activado" : "join-desactivado");
            }
            default -> messages.send(player, "join-ayuda");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) {
            return List.of();
        }
        String typed = args[0].toLowerCase(Locale.ROOT);
        return List.of("set", "reset", "toggle").stream().filter(s -> s.startsWith(typed)).toList();
    }
}
