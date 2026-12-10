package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.ModeloCalzado;

public record ModeloResponse(
        Long id,
        String marca,
        String modelo
) {
    public static ModeloResponse de(ModeloCalzado m) {
        return new ModeloResponse(m.getId(), m.getMarca(), m.getModelo());
    }
}
