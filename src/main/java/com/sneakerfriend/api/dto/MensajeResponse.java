package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Mensaje;

import java.time.LocalDateTime;

public record MensajeResponse(
        Long id,
        Long emisorId,
        String emisorNombre,
        String texto,
        LocalDateTime fechaEnvio,
        boolean leido,
        boolean propio
) {
    public static MensajeResponse de(Mensaje m, Long usuarioId) {
        return new MensajeResponse(
                m.getId(),
                m.getEmisor().getId(),
                m.getEmisor().getNombre(),
                m.getTexto(),
                m.getFechaEnvio(),
                m.isLeido(),
                m.getEmisor().getId().equals(usuarioId));
    }
}
