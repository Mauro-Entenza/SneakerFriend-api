package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Usuario;

public record PerfilPublicoResponse(
        Long id,
        String nombre,
        String ciudad,
        long acuerdosFinalizados,
        String fotoUrl
) {
    public static PerfilPublicoResponse de(Usuario u, long acuerdosFinalizados) {
        return new PerfilPublicoResponse(u.getId(), u.getNombre(), u.getCiudad(), acuerdosFinalizados, FotoUrl.de(u));
    }
}
