package com.sneakerfriend.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnviarMensajeRequest(
        @NotBlank(message = "no puede estar vacío")
        @Size(max = 1000, message = "no puede superar 1000 caracteres")
        String texto
) {
}
