package com.sneakerfriend.api.controller;

import com.sneakerfriend.api.dto.PublicacionRequest;
import com.sneakerfriend.api.dto.PublicacionResponse;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.service.PublicacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/publicaciones")
@Tag(name = "Publicaciones", description = "Necesidades de calzado y emparejamiento")
@SecurityRequirement(name = "bearerAuth")
public class PublicacionController {

    private final PublicacionService publicacionService;

    public PublicacionController(PublicacionService publicacionService) {
        this.publicacionService = publicacionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear publicación", description = "Indica el modelo, la talla y el pie que necesitas")
    public PublicacionResponse crear(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                     @Valid @RequestBody PublicacionRequest request) {
        return publicacionService.crear(actual.getId(), request);
    }

    @GetMapping
    @Operation(summary = "Buscar publicaciones",
            description = "Publicaciones activas de otros usuarios. Todos los filtros son opcionales")
    public List<PublicacionResponse> buscar(
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
            @Parameter(description = "Texto a buscar en la marca") @RequestParam(required = false) String marca,
            @RequestParam(required = false) Long modeloId,
            @Parameter(description = "Talla europea, por ejemplo 42.5") @RequestParam(required = false) BigDecimal talla,
            @RequestParam(required = false) Pie pie) {
        return publicacionService.buscar(actual.getId(), marca, modeloId, talla, pie);
    }

    @GetMapping("/mias")
    @Operation(summary = "Mis publicaciones", description = "Todas, en cualquier estado, de la más reciente a la más antigua")
    public List<PublicacionResponse> mias(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual) {
        return publicacionService.listarMias(actual.getId());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una publicación")
    public PublicacionResponse detalle(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                       @PathVariable Long id) {
        return publicacionService.obtener(actual.getId(), id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Editar publicación", description = "Solo el autor, y solo si está ACTIVA")
    public PublicacionResponse editar(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                      @PathVariable Long id,
                                      @Valid @RequestBody PublicacionRequest request) {
        return publicacionService.editar(actual.getId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cerrar publicación", description = "Pasa a CERRADA; no se borra de la base de datos")
    public void cerrar(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                       @PathVariable Long id) {
        publicacionService.cerrar(actual.getId(), id);
    }

    @GetMapping("/{id}/coincidencias")
    @Operation(summary = "Coincidencias de mi publicación",
            description = "Publicaciones de otros usuarios con el mismo modelo y talla que necesitan el pie contrario")
    public List<PublicacionResponse> coincidencias(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                                   @PathVariable Long id) {
        return publicacionService.buscarCoincidencias(actual.getId(), id);
    }
}
