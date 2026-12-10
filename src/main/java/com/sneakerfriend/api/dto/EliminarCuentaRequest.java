package com.sneakerfriend.api.dto;

import jakarta.validation.constraints.NotBlank;

public record EliminarCuentaRequest(
        @NotBlank(message = "Escribe tu contraseña")
        String password
) {
}
