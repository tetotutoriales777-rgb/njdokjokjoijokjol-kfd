package com.cynthistuff.mission;

import org.bukkit.Bukkit;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Comprueba periodicamente el bioma y la distancia recorrida a pie de cada jugador. */
public final class ExplorationTask implements Runnable {

    private final MissionService missions;
    private final Map<UUID, Integer> lastDistance = new HashMap<>();
    private final Map<UUID, Integer> spare = new HashMap<>();

    public ExplorationTask(MissionService missions) {
        this.missions = missions;
    }

    @Override
    public void run() {
        lastDistance.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        spare.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            // Centimetros andando, corriendo y agachado (no cuenta volar ni ir montado).
            int now = player.getStatistic(Statistic.WALK_ONE_CM)
                    + player.getStatistic(Statistic.SPRINT_ONE_CM)
                    + player.getStatistic(Statistic.CROUCH_ONE_CM);
            Integer before = lastDistance.put(id, now);
            if (!missions.canProgress(player)) {
                continue;
            }
            missions.visitBiome(player,
                    player.getLocation().getBlock().getBiome().getKey().getKey());
            if (before != null && now > before) {
                int centimetres = spare.getOrDefault(id, 0) + now - before;
                spare.put(id, centimetres % 100);
                missions.add(player, MissionType.CAMINAR, null, centimetres / 100);
            }
        }
    }
}
