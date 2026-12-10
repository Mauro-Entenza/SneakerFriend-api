package com.sneakerfriend.api.dto;

import jakarta.validation.constraints.NotNull;

public record ProponerAcuerdoRequest(
        @NotNull(message = "es obligatoria")
        Long publicacionPropiaId,

        @NotNull(message = "es obligatoria")
        Long publicacionAjenaId
) {
}
