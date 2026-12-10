package com.sneakerfriend.api.controller;

import com.sneakerfriend.api.dto.AcuerdoResponse;
import com.sneakerfriend.api.dto.CambiarEstadoRequest;
import com.sneakerfriend.api.dto.HistorialResponse;
import com.sneakerfriend.api.dto.ProponerAcuerdoRequest;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.service.AcuerdoService;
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
@RequestMapping("/api/acuerdos")
@Tag(name = "Acuerdos", description = "Propuestas de compra compartida y seguimiento de su estado")
@SecurityRequirement(name = "bearerAuth")
public class AcuerdoController {

    private final AcuerdoService acuerdoService;

    public AcuerdoController(AcuerdoService acuerdoService) {
        this.acuerdoService = acuerdoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Proponer un acuerdo",
            description = "A partir de una coincidencia: tu publicación y la de la otra persona")
    public AcuerdoResponse proponer(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                    @Valid @RequestBody ProponerAcuerdoRequest request) {
        return acuerdoService.proponer(actual.getId(), request);
    }

    @GetMapping
    @Operation(summary = "Mis acuerdos", description = "Propuestos y recibidos, del más reciente al más antiguo")
    public List<AcuerdoResponse> mios(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual) {
        return acuerdoService.listarMios(actual.getId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un acuerdo")
    public AcuerdoResponse detalle(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                   @PathVariable Long id) {
        return acuerdoService.obtener(actual.getId(), id);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar el estado",
            description = "ACEPTADO, RECHAZADO, COMPRADO, ENTREGADO, FINALIZADO o CANCELADO. "
                    + "Consulta 'accionesDisponibles' para saber cuáles puedes usar. "
                    + "FINALIZADO necesita la confirmación de los dos participantes.")
    public AcuerdoResponse cambiarEstado(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                         @PathVariable Long id,
                                         @Valid @RequestBody CambiarEstadoRequest request) {
        return acuerdoService.cambiarEstado(actual.getId(), id, request.estado());
    }

    @GetMapping("/{id}/historial")
    @Operation(summary = "Historial de estados", description = "Quién cambió cada estado y cuándo")
    public List<HistorialResponse> historial(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                             @PathVariable Long id) {
        return acuerdoService.historial(actual.getId(), id);
    }
}
