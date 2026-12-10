package com.sneakerfriend.api.entity;

import java.util.EnumSet;
import java.util.Set;

public enum EstadoAcuerdo {
    PENDIENTE,
    ACEPTADO,
    RECHAZADO,
    COMPRADO,
    ENTREGADO,
    FINALIZADO,
    CANCELADO;

    public Set<EstadoAcuerdo> siguientesPermitidos() {
        return switch (this) {
            case PENDIENTE -> EnumSet.of(ACEPTADO, RECHAZADO, CANCELADO);
            case ACEPTADO -> EnumSet.of(COMPRADO, CANCELADO);
            case COMPRADO -> EnumSet.of(ENTREGADO);
            case ENTREGADO -> EnumSet.of(FINALIZADO);
            case RECHAZADO, FINALIZADO, CANCELADO -> EnumSet.noneOf(EstadoAcuerdo.class);
        };
    }

    public boolean puedePasarA(EstadoAcuerdo nuevo) {
        return siguientesPermitidos().contains(nuevo);
    }

    public boolean esFinal() {
        return this == RECHAZADO || this == FINALIZADO || this == CANCELADO;
    }
}
