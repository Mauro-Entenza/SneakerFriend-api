package com.sneakerfriend.api.controller;

import com.sneakerfriend.api.dto.EnviarMensajeRequest;
import com.sneakerfriend.api.dto.MensajeResponse;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.service.MensajeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/acuerdos/{acuerdoId}/mensajes")
@Tag(name = "Chat", description = "Mensajes entre los dos participantes de un acuerdo")
@SecurityRequirement(name = "bearerAuth")
public class MensajeController {

    private final MensajeService mensajeService;

    public MensajeController(MensajeService mensajeService) {
        this.mensajeService = mensajeService;
    }

    @GetMapping
    @Operation(summary = "Ver mensajes", description = "Devuelve el chat en orden y marca como leídos los recibidos")
    public List<MensajeResponse> listar(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                        @PathVariable Long acuerdoId) {
        return mensajeService.listar(actual.getId(), acuerdoId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Enviar mensaje", description = "No se puede escribir cuando el acuerdo ha terminado")
    public MensajeResponse enviar(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                  @PathVariable Long acuerdoId,
                                  @Valid @RequestBody EnviarMensajeRequest request) {
        return mensajeService.enviar(actual.getId(), acuerdoId, request);
    }
}
