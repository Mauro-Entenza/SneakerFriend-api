package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.Mensaje;
import com.sneakerfriend.api.entity.Usuario;

import java.time.LocalDateTime;

public record ChatResumenResponse(
        Long acuerdoId,
        EstadoAcuerdo estado,
        ModeloResponse modelo,
        Interlocutor otroUsuario,
        UltimoMensaje ultimoMensaje,
        long mensajesSinLeer,
        boolean chatAbierto,
        LocalDateTime fechaActividad
) {

    public record Interlocutor(Long id, String nombre, String fotoUrl) {
    }

    public record UltimoMensaje(Long id, String texto, LocalDateTime fechaEnvio, boolean propio) {
    }

    public static ChatResumenResponse de(Acuerdo a, Long usuarioId, Mensaje ultimo, long sinLeer) {
        Usuario otro = a.otroParticipante(usuarioId);

        UltimoMensaje ultimoMensaje = ultimo == null ? null : new UltimoMensaje(
                ultimo.getId(),
                ultimo.getTexto(),
                ultimo.getFechaEnvio(),
                ultimo.getEmisor().getId().equals(usuarioId));

        LocalDateTime actividad = ultimo != null ? ultimo.getFechaEnvio() : a.getFechaActualizacion();

        return new ChatResumenResponse(
                a.getId(),
                a.getEstado(),
                ModeloResponse.de(a.getPublicacionIzquierda().getModelo()),
                new Interlocutor(otro.getId(), otro.getNombre(), FotoUrl.de(otro)),
                ultimoMensaje,
                sinLeer,
                a.chatAbierto(),
                actividad);
    }
}
