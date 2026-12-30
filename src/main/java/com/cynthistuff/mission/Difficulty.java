package com.cynthistuff.mission;

import java.util.Locale;

public enum Difficulty {
    FACIL("facil", "&aFácil"),
    NORMAL("normal", "&eNormal"),
    MEDIA_DIFICIL("media-dificil", "&6Media-difícil"),
    DIFICIL("dificil", "&cDifícil");

    private final String key;
    private final String label;

    Difficulty(String key, String label) {
        this.key = key;
        this.label = label;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    static Difficulty parse(String text) {
        for (Difficulty value : values()) {
            if (value.key.equals(String.valueOf(text).toLowerCase(Locale.ROOT))) {
                return value;
            }
        }
        throw new IllegalArgumentException("dificultad desconocida: " + text);
    }
}
