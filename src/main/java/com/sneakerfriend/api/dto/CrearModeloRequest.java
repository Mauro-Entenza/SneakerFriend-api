package com.sneakerfriend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CrearModeloRequest(
        @NotBlank(message = "es obligatoria")
        @Size(max = 60, message = "no puede superar 60 caracteres")
        String marca,

        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "no puede superar 100 caracteres")
        String modelo
) {
}
