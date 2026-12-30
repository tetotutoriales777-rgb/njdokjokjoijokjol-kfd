package com.cynthistuff.mission;

import com.cynthistuff.CynthiStuff;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

/** Las 3 diarias activas (media-dificil) y el ciclo dia activo / dia de descanso. */
final class DailyRotation {

    /** Resultado de una actualizacion. */
    enum Change { NONE, NEW_MISSIONS, REST }

    private static final int AMOUNT = 3;

    private final CynthiStuff plugin;
    private final MissionRegistry registry;
    private final File file;
    private long anchor;
    private long start;
    private List<String> ids;

    DailyRotation(CynthiStuff plugin, MissionRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
        this.file = new File(plugin.getDataFolder(), "rotacion.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        // El primer ciclo empieza activo en el momento de instalar.
        this.anchor = yaml.getLong("ciclo-inicio", System.currentTimeMillis());
        this.start = yaml.getLong("inicio");
        this.ids = yaml.getStringList("misiones");
    }

    private long millis(String path, long fallback, long unit, long min) {
        return Math.max(min, plugin.getConfig().getLong(path, fallback)) * unit;
    }

    private Cycle cycle() {
        return Cycle.at(System.currentTimeMillis(), anchor,
                millis("misiones.horas-activas", 24, 3_600_000L, 1),
                millis("misiones.horas-descanso", 24, 3_600_000L, 0),
                millis("misiones.rotacion-minutos", 120, 60_000L, 1));
    }

    /** Aplica el ciclo: cambia las misiones o las retira durante el descanso. */
    Change update() {
        if (!file.exists()) {
            save();
        }
        Cycle cycle = cycle();
        if (!cycle.active()) {
            if (ids.isEmpty()) {
                return Change.NONE;
            }
            ids = new ArrayList<>();
            save();
            return Change.REST;
        }
        boolean newSlot = cycle.slotStart() != start;
        boolean missing = !ids.stream().allMatch(id -> registry.daily().containsKey(id)
                && registry.daily().get(id).difficulty() == Difficulty.MEDIA_DIFICIL);
        // Si faltaban misiones (recarga o fin del descanso) y ahora hay, se completan.
        boolean incomplete = ids.size() < Math.min(AMOUNT, count(Difficulty.MEDIA_DIFICIL));
        if (!newSlot && !missing && !incomplete) {
            return Change.NONE;
        }
        List<String> previous = ids;
        ids = new ArrayList<>(pick(Difficulty.MEDIA_DIFICIL, AMOUNT, previous));
        start = cycle.slotStart();
        save();
        return newSlot ? Change.NEW_MISSIONS : Change.NONE;
    }

    private int count(Difficulty difficulty) {
        return (int) registry.daily().values().stream().filter(m -> m.difficulty() == difficulty).count();
    }

    /** Elige al azar, evitando las del periodo anterior si hay suficientes. */
    private List<String> pick(Difficulty difficulty, int amount, List<String> previous) {
        List<String> fresh = new ArrayList<>();
        List<String> used = new ArrayList<>();
        for (Mission mission : registry.daily().values()) {
            if (mission.difficulty() == difficulty) {
                (previous.contains(mission.id()) ? used : fresh).add(mission.id());
            }
        }
        Collections.shuffle(fresh);
        Collections.shuffle(used);
        fresh.addAll(used);
        if (fresh.size() < amount) {
            plugin.getLogger().warning("Faltan misiones diarias de dificultad " + difficulty.key());
        }
        return fresh.subList(0, Math.min(amount, fresh.size()));
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("ciclo-inicio", anchor);
        yaml.set("inicio", start);
        yaml.set("misiones", ids);
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "No se pudo guardar rotacion.yml", e);
        }
    }

    long id() {
        return start;
    }

    boolean active() {
        return cycle().active();
    }

    long millisLeft() {
        return cycle().millisLeft();
    }

    List<Mission> missions() {
        if (!active()) {
            return List.of();
        }
        return ids.stream().map(registry.daily()::get).filter(m -> m != null).toList();
    }
}
