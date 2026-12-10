package com.sneakerfriend.api.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "es obligatorio")
        String email,

        @NotBlank(message = "es obligatoria")
        String password
) {
}
