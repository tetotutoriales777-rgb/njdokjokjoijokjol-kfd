package com.cynthistuff.mission;

public enum MissionType {
    ROMPER("Romper"),
    MATAR("Derrotar"),
    FABRICAR("Fabricar"),
    PESCAR("Pescar"),
    CAMINAR("Recorrer a pie (bloques)"),
    EXPLORAR("Descubrir biomas");

    private final String label;

    MissionType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
