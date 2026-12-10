package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Usuario;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UsuarioResponse(
        Long id,
        String nombre,
        String email,
        Pie pie,
        BigDecimal tallaHabitual,
        String ciudad,
        LocalDateTime fechaRegistro,
        boolean perfilCompleto,
        String fotoUrl
) {
    public static UsuarioResponse de(Usuario u) {
        boolean completo = u.getPie() != null && u.getTallaHabitual() != null;
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getPie(),
                u.getTallaHabitual(), u.getCiudad(), u.getFechaRegistro(), completo, FotoUrl.de(u));
    }
}
