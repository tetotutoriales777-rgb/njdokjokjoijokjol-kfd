package com.cynthistuff.mission;

/**
 * Ciclo de las diarias: un tramo activo seguido de uno de descanso, sin fin.
 *
 * @param active      true si ahora se pueden hacer
 * @param slotStart   inicio del bloque de misiones actual (solo si esta activo)
 * @param millisLeft  tiempo hasta el siguiente cambio (o hasta que vuelvan)
 */
record Cycle(boolean active, long slotStart, long millisLeft) {

    static Cycle at(long now, long anchor, long activeMillis, long restMillis, long rotationMillis) {
        long length = activeMillis + restMillis;
        long phase = Math.floorMod(now - anchor, length);
        if (phase >= activeMillis) {
            return new Cycle(false, 0, length - phase);
        }
        long inSlot = phase % rotationMillis;
        return new Cycle(true, now - inSlot, Math.min(rotationMillis - inSlot, activeMillis - phase));
    }
}
