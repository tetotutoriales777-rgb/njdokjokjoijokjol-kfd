package com.cynthistuff.command;

import com.cynthistuff.CynthiStuff;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.List;
import java.util.logging.Level;

public final class CynthiStuffCommand implements TabExecutor {

    private final CynthiStuff plugin;

    public CynthiStuffCommand(CynthiStuff plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            plugin.messages().send(sender, "info", "{version}", plugin.getPluginMeta().getVersion());
            return true;
        }
        if (!args[0].equalsIgnoreCase("reload")) {
            return false;
        }
        if (!sender.hasPermission("cynthistuff.reload")) {
            plugin.messages().send(sender, "sin-permiso");
            return true;
        }
        try {
            plugin.reloadPlugin();
            plugin.messages().send(sender, "recargado");
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error al recargar", e);
            plugin.messages().send(sender, "error-recarga", "{error}", String.valueOf(e.getMessage()));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("cynthistuff.reload")
                && "reload".startsWith(args[0].toLowerCase())) {
            return List.of("reload");
        }
        return List.of();
    }
}
