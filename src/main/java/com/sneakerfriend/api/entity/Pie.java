package com.sneakerfriend.api.entity;

public enum Pie {
    IZQUIERDO,
    DERECHO;

    public Pie contrario() {
        return this == IZQUIERDO ? DERECHO : IZQUIERDO;
    }
}
