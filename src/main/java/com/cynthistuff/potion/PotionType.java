package com.cynthistuff.potion;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Color;

/** Las pociones propias. id se usa en config.yml, en los datos guardados y en el objeto. */
public enum PotionType {
    TRANQUILITY("tranquilidad", "Poción de Tranquilidad", "Tranquilidad", "&b",
            Color.AQUA, BossBar.Color.BLUE, 120, 600, 48,
            "Evita que aparezcan monstruos nuevos.", "Los que ya están se quedan."),
    PHANTOM("fantasmas", "Poción Antifantasmas", "Antifantasmas", "&d",
            Color.PURPLE, BossBar.Color.PURPLE, 300, 900, 64,
            "Evita que aparezcan phantoms y un rayo", "elimina a los que estén cerca.");

    final String id;
    final String displayName;
    final String shortName;
    final String colorCode;
    final Color color;
    final BossBar.Color barColor;
    final int defaultDuration;
    final int defaultCooldown;
    final int defaultRadius;
    final String[] effect;

    PotionType(String id, String displayName, String shortName, String colorCode, Color color,
               BossBar.Color barColor, int defaultDuration, int defaultCooldown, int defaultRadius,
               String... effect) {
        this.id = id;
        this.displayName = displayName;
        this.shortName = shortName;
        this.colorCode = colorCode;
        this.color = color;
        this.barColor = barColor;
        this.defaultDuration = defaultDuration;
        this.defaultCooldown = defaultCooldown;
        this.defaultRadius = defaultRadius;
        this.effect = effect;
    }

    public String displayName() {
        return displayName;
    }
}
