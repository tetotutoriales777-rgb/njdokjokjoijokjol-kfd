package com.cynthistuff.command;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.mission.MissionMenu;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

public final class MisionesCommand implements TabExecutor {

    private final CynthiStuff plugin;
    private final MissionMenu menu;

    public MisionesCommand(CynthiStuff plugin, MissionMenu menu) {
        this.plugin = plugin;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "solo-jugadores");
        } else if (!plugin.featureEnabled("misiones")) {
            plugin.messages().send(sender, "funcion-desactivada");
        } else {
            menu.open(player);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
