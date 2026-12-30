package com.cynthistuff.data;

import com.cynthistuff.CynthiStuff;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Un archivo por jugador en plugins/CynthiStuff/jugadores/. Solo se usa desde el hilo principal. */
public final class PlayerDataStore {

    private final CynthiStuff plugin;
    private final File folder;
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    public PlayerDataStore(CynthiStuff plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "jugadores");
    }

    public PlayerData get(UUID id) {
        return cache.computeIfAbsent(id, this::load);
    }

    public void unload(UUID id) {
        PlayerData data = cache.get(id);
        if (data == null) {
            return;
        }
        if (data.dirty) {
            save(data);
        }
        // Si el guardado fallo se conserva en memoria para reintentarlo.
        if (!data.dirty) {
            cache.remove(id);
        }
    }

    public void saveDirty() {
        for (PlayerData data : new ArrayList<>(cache.values())) {
            if (data.dirty) {
                save(data);
            }
        }
    }

    private PlayerData load(UUID id) {
        PlayerData data = new PlayerData(id);
        File file = new File(folder, id + ".yml");
        if (!file.exists()) {
            return data;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file);
        } catch (IOException | InvalidConfigurationException e) {
            plugin.getLogger().log(Level.SEVERE, "Datos danados, se conserva una copia: " + file.getName(), e);
            File backup = new File(folder, id + ".yml.roto-" + System.currentTimeMillis());
            if (!file.renameTo(backup)) {
                plugin.getLogger().severe("No se pudo renombrar " + file.getName());
            }
            return data;
        }
        data.joinMessage = yaml.getString("entrada.mensaje");
        data.joinEnabled = yaml.getBoolean("entrada.activado", true);
        data.rotation = yaml.getLong("diarias.rotacion");
        data.dailyCompleted = yaml.getInt("diarias.completadas-total");
        data.specialRewardGiven = yaml.getBoolean("diarias.premio-especial-entregado");
        ConfigurationSection potions = yaml.getConfigurationSection("pociones");
        if (potions != null) {
            for (String key : potions.getKeys(false)) {
                data.potionUntil.put(key, potions.getLong(key + ".activa-hasta"));
                data.potionReady.put(key, potions.getLong(key + ".lista-en"));
            }
        }
        readProgress(yaml.getConfigurationSection("diarias.progreso"), data.daily);
        readProgress(yaml.getConfigurationSection("generales"), data.general);
        return data;
    }

    private void readProgress(ConfigurationSection section, Map<String, PlayerData.Progress> target) {
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            PlayerData.Progress progress = new PlayerData.Progress();
            progress.amount = section.getInt(key + ".cantidad");
            progress.completed = section.getBoolean(key + ".completada");
            progress.visited.addAll(section.getStringList(key + ".visitados"));
            target.put(key, progress);
        }
    }

    public void save(PlayerData data) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("entrada.mensaje", data.joinMessage);
        yaml.set("entrada.activado", data.joinEnabled);
        yaml.set("diarias.rotacion", data.rotation);
        yaml.set("diarias.completadas-total", data.dailyCompleted);
        yaml.set("diarias.premio-especial-entregado", data.specialRewardGiven);
        data.potionUntil.forEach((key, value) -> yaml.set("pociones." + key + ".activa-hasta", value));
        data.potionReady.forEach((key, value) -> yaml.set("pociones." + key + ".lista-en", value));
        writeProgress(yaml, "diarias.progreso.", data.daily);
        writeProgress(yaml, "generales.", data.general);
        try {
            Files.createDirectories(folder.toPath());
            File temp = new File(folder, data.id() + ".yml.tmp");
            yaml.save(temp);
            Files.move(temp.toPath(), new File(folder, data.id() + ".yml").toPath(),
                    StandardCopyOption.REPLACE_EXISTING);
            data.dirty = false;
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "No se pudieron guardar los datos de " + data.id(), e);
        }
    }

    private void writeProgress(YamlConfiguration yaml, String path, Map<String, PlayerData.Progress> map) {
        map.forEach((id, progress) -> {
            yaml.set(path + id + ".cantidad", progress.amount);
            yaml.set(path + id + ".completada", progress.completed);
            if (!progress.visited.isEmpty()) {
                yaml.set(path + id + ".visitados", List.copyOf(progress.visited));
            }
        });
    }
}
