package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Pie;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ActualizarPerfilRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 100, message = "no puede superar 100 caracteres")
        String nombre,

        @NotNull(message = "es obligatorio (IZQUIERDO o DERECHO)")
        Pie pie,

        @NotNull(message = "es obligatoria")
        @DecimalMin(value = "15.0", message = "debe ser como mínimo 15")
        @DecimalMax(value = "50.0", message = "debe ser como máximo 50")
        @Digits(integer = 2, fraction = 1, message = "admite como mucho un decimal (por ejemplo 42.5)")
        BigDecimal tallaHabitual,

        @Size(max = 100, message = "no puede superar 100 caracteres")
        String ciudad
) {
}
