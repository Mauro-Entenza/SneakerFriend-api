package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.HistorialEstado;

import java.time.LocalDateTime;

public record HistorialResponse(
        EstadoAcuerdo estado,
        LocalDateTime fecha,
        Long usuarioId,
        String usuarioNombre
) {
    public static HistorialResponse de(HistorialEstado h) {
        return new HistorialResponse(h.getEstado(), h.getFecha(), h.getUsuario().getId(), h.getUsuario().getNombre());
    }
}
