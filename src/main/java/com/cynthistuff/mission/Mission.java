package com.cynthistuff.mission;

import org.bukkit.Material;

import java.util.Set;

/**
 * Definicion de una mision. Los objetivos son nombres en mayusculas (Material o
 * EntityType) o claves de bioma en minusculas, segun el tipo.
 */
public record Mission(String id, String name, boolean daily, Difficulty difficulty, MissionType type,
                      Set<String> targets, int amount, Material icon, Reward reward) {

    public boolean matches(String target) {
        return targets.contains(target);
    }
}
