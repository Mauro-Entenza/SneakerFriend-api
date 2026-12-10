package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Usuario;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public record AcuerdoResponse(
        Long id,
        EstadoAcuerdo estado,
        PublicacionResponse publicacionIzquierda,
        PublicacionResponse publicacionDerecha,
        Pie miPie,
        Participante otroUsuario,
        boolean propuestoPorMi,
        ConfirmacionFinal confirmacionFinal,
        List<EstadoAcuerdo> accionesDisponibles,
        long mensajesSinLeer,
        boolean chatAbierto,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaActualizacion
) {

    private static final Set<EstadoAcuerdo> CONTACTO_VISIBLE =
            EnumSet.of(EstadoAcuerdo.ACEPTADO, EstadoAcuerdo.COMPRADO, EstadoAcuerdo.ENTREGADO, EstadoAcuerdo.FINALIZADO);

    public record Participante(Long id, String nombre, String ciudad, String email, String fotoUrl) {
    }

    public record ConfirmacionFinal(boolean yo, boolean otro) {
    }

    public static AcuerdoResponse de(Acuerdo a, Long usuarioId, List<EstadoAcuerdo> acciones, long mensajesSinLeer) {
        Usuario otro = a.otroParticipante(usuarioId);
        String email = CONTACTO_VISIBLE.contains(a.getEstado()) && !otro.isEliminado() ? otro.getEmail() : null;

        return new AcuerdoResponse(
                a.getId(),
                a.getEstado(),
                PublicacionResponse.de(a.getPublicacionIzquierda(), usuarioId),
                PublicacionResponse.de(a.getPublicacionDerecha(), usuarioId),
                a.pieDe(usuarioId),
                new Participante(otro.getId(), otro.getNombre(), otro.getCiudad(), email, FotoUrl.de(otro)),
                a.getPropuestoPor().getId().equals(usuarioId),
                new ConfirmacionFinal(a.haConfirmadoFinal(usuarioId), a.haConfirmadoFinal(otro.getId())),
                acciones,
                mensajesSinLeer,
                a.chatAbierto(),
                a.getFechaCreacion(),
                a.getFechaActualizacion());
    }
}
