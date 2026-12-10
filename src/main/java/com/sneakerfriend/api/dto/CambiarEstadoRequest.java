package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.EstadoAcuerdo;
import jakarta.validation.constraints.NotNull;

public record CambiarEstadoRequest(
        @NotNull(message = "es obligatorio")
        EstadoAcuerdo estado
) {
}
