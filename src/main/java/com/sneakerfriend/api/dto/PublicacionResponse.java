package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import com.sneakerfriend.api.entity.Usuario;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PublicacionResponse(
        Long id,
        ModeloResponse modelo,
        BigDecimal talla,
        Pie pie,
        String descripcion,
        EstadoPublicacion estado,
        LocalDateTime fechaCreacion,
        Autor autor,
        boolean propia
) {
    public record Autor(Long id, String nombre, String ciudad, String fotoUrl) {
        static Autor de(Usuario u) {
            return new Autor(u.getId(), u.getNombre(), u.getCiudad(), FotoUrl.de(u));
        }
    }

    public static PublicacionResponse de(Publicacion p, Long usuarioActualId) {
        Usuario autor = p.getUsuario();
        return new PublicacionResponse(
                p.getId(),
                ModeloResponse.de(p.getModelo()),
                p.getTalla(),
                p.getPie(),
                p.getDescripcion(),
                p.getEstado(),
                p.getFechaCreacion(),
                Autor.de(autor),
                autor.getId().equals(usuarioActualId));
    }
}
