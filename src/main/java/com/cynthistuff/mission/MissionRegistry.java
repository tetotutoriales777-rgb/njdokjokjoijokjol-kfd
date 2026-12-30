package com.cynthistuff.mission;

import com.cynthistuff.CynthiStuff;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Lee misiones.yml. Una mision mal escrita se omite con un aviso en consola. */
public final class MissionRegistry {

    private final CynthiStuff plugin;
    private final Map<String, Mission> daily = new LinkedHashMap<>();
    private final Map<String, Mission> general = new LinkedHashMap<>();

    public MissionRegistry(CynthiStuff plugin) {
        this.plugin = plugin;
    }

    public void load() {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                new File(plugin.getDataFolder(), "misiones.yml"));
        load(yaml.getConfigurationSection("diarias"), true, daily);
        load(yaml.getConfigurationSection("generales"), false, general);
    }

    private void load(ConfigurationSection section, boolean isDaily, Map<String, Mission> target) {
        target.clear();
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            try {
                target.put(id, parse(id, section.getConfigurationSection(id), isDaily));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Mision '" + id + "' omitida: " + e.getMessage());
            }
        }
    }

    private Mission parse(String id, ConfigurationSection s, boolean isDaily) {
        if (s == null) {
            throw new IllegalArgumentException("formato incorrecto");
        }
        Difficulty difficulty = Difficulty.parse(s.getString("dificultad"));
        MissionType type = MissionType.valueOf(s.getString("tipo", "").toUpperCase(Locale.ROOT));
        int amount = s.getInt("cantidad");
        if (amount <= 0) {
            throw new IllegalArgumentException("cantidad debe ser mayor que 0");
        }

        Set<String> targets = new HashSet<>();
        for (String raw : s.getStringList("objetivos")) {
            switch (type) {
                case ROMPER, FABRICAR -> targets.add(material(raw).name());
                case MATAR -> targets.add(EntityType.valueOf(raw.toUpperCase(Locale.ROOT)).name());
                case EXPLORAR -> targets.add(raw.toLowerCase(Locale.ROOT));
                default -> throw new IllegalArgumentException(type + " no usa objetivos");
            }
        }
        if (targets.isEmpty() && (type == MissionType.ROMPER || type == MissionType.MATAR
                || type == MissionType.FABRICAR)) {
            throw new IllegalArgumentException("faltan objetivos");
        }
        if (type == MissionType.EXPLORAR && !targets.isEmpty() && amount > targets.size()) {
            throw new IllegalArgumentException("cantidad supera el numero de biomas indicados");
        }

        ConfigurationSection reward = s.getConfigurationSection("recompensa");
        if (reward == null) {
            reward = plugin.getConfig().getConfigurationSection("recompensas." + difficulty.key());
        }
        return new Mission(id, s.getString("nombre", id), isDaily, difficulty, type, targets, amount,
                material(s.getString("icono", "PAPER")), reward(reward));
    }

    private Reward reward(ConfigurationSection section) {
        if (section == null) {
            return new Reward(List.of());
        }
        List<ItemStack> items = new ArrayList<>();
        for (String entry : section.getStringList("objetos")) {
            String[] parts = entry.trim().split("\\s+");
            // NumberFormatException es un IllegalArgumentException.
            int count = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
            if (count < 1 || count > 2304) {
                throw new IllegalArgumentException("cantidad de recompensa no valida: " + entry);
            }
            items.add(new ItemStack(material(parts[0]), count));
        }
        return new Reward(items);
    }

    private static Material material(String name) {
        Material material = Material.matchMaterial(name);
        if (material == null || material.isAir()) {
            throw new IllegalArgumentException("material desconocido: " + name);
        }
        return material;
    }

    public Map<String, Mission> daily() {
        return daily;
    }

    public Map<String, Mission> general() {
        return general;
    }
}
