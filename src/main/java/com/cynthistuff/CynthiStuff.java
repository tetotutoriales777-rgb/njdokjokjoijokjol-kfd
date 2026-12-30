package com.cynthistuff;

import com.cynthistuff.command.CynthiStuffCommand;
import com.cynthistuff.command.JoinMsgCommand;
import com.cynthistuff.command.MisionesCommand;
import com.cynthistuff.crafting.SpecialRecipes;
import com.cynthistuff.data.PlayerDataStore;
import com.cynthistuff.listener.AnvilListener;
import com.cynthistuff.listener.JoinListener;
import com.cynthistuff.listener.TotemListener;
import com.cynthistuff.mission.ExplorationTask;
import com.cynthistuff.mission.MissionListener;
import com.cynthistuff.mission.MissionMenu;
import com.cynthistuff.mission.MissionRegistry;
import com.cynthistuff.mission.MissionService;
import com.cynthistuff.mission.PlacedBlockTracker;
import com.cynthistuff.potion.Potions;
import com.cynthistuff.util.Messages;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Objects;

/** Clase principal: crea los servicios y registra comandos y eventos. */
public final class CynthiStuff extends JavaPlugin {

    private Messages messages;
    private PlayerDataStore playerData;
    private MissionRegistry registry;
    private MissionService missions;
    private MissionMenu menu;
    private SpecialRecipes recipes;
    private Potions potions;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "misiones.yml").exists()) {
            saveResource("misiones.yml", false);
        }

        messages = new Messages(this);
        playerData = new PlayerDataStore(this);
        registry = new MissionRegistry(this);
        registry.load();
        missions = new MissionService(this, registry, playerData);
        potions = new Potions(this, playerData);
        recipes = new SpecialRecipes(this, potions);
        menu = new MissionMenu(this, registry, missions, recipes);

        PluginManager pm = getServer().getPluginManager();
        PlacedBlockTracker tracker = new PlacedBlockTracker(this);
        pm.registerEvents(tracker, this);
        pm.registerEvents(new MissionListener(this, missions, tracker), this);
        pm.registerEvents(menu, this);
        pm.registerEvents(new AnvilListener(), this);
        pm.registerEvents(recipes, this);
        pm.registerEvents(potions, this);
        // Contadores de las pociones y rayos contra phantoms.
        getServer().getScheduler().runTaskTimer(this, potions::tick, 10L, 10L);
        recipes.register();
        pm.registerEvents(new TotemListener(this), this);
        pm.registerEvents(new JoinListener(this, playerData), this);

        register("misiones", new MisionesCommand(this, menu));
        register("joinmsg", new JoinMsgCommand(this, playerData));
        register("cynthistuff", new CynthiStuffCommand(this));

        // Cada segundo: rotacion de misiones y refresco del menu.
        getServer().getScheduler().runTaskTimer(this, () -> {
            missions.tick();
            menu.refreshOpenMenus();
        }, 20L, 20L);
        // Cada 2 segundos: exploracion y distancia.
        getServer().getScheduler().runTaskTimer(this, new ExplorationTask(missions), 40L, 40L);
        // Cada minuto: guardar el progreso pendiente.
        getServer().getScheduler().runTaskTimer(this, playerData::saveDirty, 1200L, 1200L);

        missions.tick();
    }

    @Override
    public void onDisable() {
        if (menu != null) {
            menu.closeAll();
        }
        if (potions != null) {
            potions.hideAll();
        }
        if (recipes != null) {
            recipes.unregister();
        }
        if (playerData != null) {
            playerData.saveDirty();
        }
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand command = Objects.requireNonNull(getCommand(name), "Falta el comando " + name);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    /** Recarga config.yml y misiones.yml. Si hay un error de sintaxis, no cambia nada. */
    public void reloadPlugin() throws IOException, InvalidConfigurationException {
        for (String name : new String[] {"config.yml", "misiones.yml"}) {
            File file = new File(getDataFolder(), name);
            if (file.exists()) {
                try {
                    new YamlConfiguration().load(file);
                } catch (InvalidConfigurationException e) {
                    throw new InvalidConfigurationException(name + ": " + e.getMessage());
                }
            }
        }
        saveDefaultConfig();
        if (!new File(getDataFolder(), "misiones.yml").exists()) {
            saveResource("misiones.yml", false);
        }
        reloadConfig();
        menu.closeAll();
        registry.load();
        recipes.register();
        missions.tick();
    }

    public Messages messages() {
        return messages;
    }

    public boolean featureEnabled(String feature) {
        return getConfig().getBoolean("funciones." + feature, true);
    }
}
