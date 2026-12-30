package com.cynthistuff.data;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Datos guardados de un jugador. Cada cambio marca el objeto como pendiente de guardar. */
public final class PlayerData {

    /** Progreso de una mision. */
    public static final class Progress {
        int amount;
        boolean completed;
        final Set<String> visited = new HashSet<>();

        public int amount() {
            return amount;
        }

        public boolean completed() {
            return completed;
        }
    }

    private final UUID id;
    String joinMessage;
    boolean joinEnabled = true;
    long rotation;
    int dailyCompleted;
    boolean specialRewardGiven;
    final Map<String, Long> potionUntil = new HashMap<>();
    final Map<String, Long> potionReady = new HashMap<>();
    final Map<String, Progress> daily = new HashMap<>();
    final Map<String, Progress> general = new HashMap<>();
    boolean dirty;

    PlayerData(UUID id) {
        this.id = id;
    }

    public UUID id() {
        return id;
    }

    public String joinMessage() {
        return joinMessage;
    }

    public void setJoinMessage(String message) {
        joinMessage = message;
        dirty = true;
    }

    public boolean joinEnabled() {
        return joinEnabled;
    }

    public void setJoinEnabled(boolean enabled) {
        joinEnabled = enabled;
        dirty = true;
    }

    public long potionActiveUntil(String potion) {
        return potionUntil.getOrDefault(potion, 0L);
    }

    public long potionReadyAt(String potion) {
        return potionReady.getOrDefault(potion, 0L);
    }

    public void startPotion(String potion, long activeUntil, long readyAt) {
        potionUntil.put(potion, activeUntil);
        potionReady.put(potion, readyAt);
        dirty = true;
    }

    /** Borra el progreso diario si pertenece a una rotacion anterior. */
    public void syncRotation(long current) {
        if (rotation != current) {
            rotation = current;
            daily.clear();
            dirty = true;
        }
    }

    public Progress progress(boolean isDaily, String missionId) {
        return (isDaily ? daily : general).computeIfAbsent(missionId, key -> new Progress());
    }

    /** Suma avance sin pasar de la meta. */
    public void add(Progress progress, int amount, int target) {
        progress.amount = (int) Math.min(target, (long) progress.amount + amount);
        dirty = true;
    }

    /** Devuelve true si la clave (un bioma) no se habia visitado. */
    public boolean visit(Progress progress, String key) {
        boolean added = progress.visited.add(key);
        dirty |= added;
        return added;
    }

    public void complete(Progress progress, boolean isDaily) {
        progress.completed = true;
        if (isDaily) {
            dailyCompleted++;
        }
        dirty = true;
    }

    public int dailyCompleted() {
        return dailyCompleted;
    }

    public boolean specialRewardGiven() {
        return specialRewardGiven;
    }

    public void markSpecialRewardGiven() {
        specialRewardGiven = true;
        dirty = true;
    }
}
