package com.sneakerfriend.api.controller;

import com.sneakerfriend.api.dto.CrearModeloRequest;
import com.sneakerfriend.api.dto.ModeloResponse;
import com.sneakerfriend.api.service.ModeloService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/modelos")
@Tag(name = "Modelos de calzado", description = "Catálogo de marcas y modelos")
@SecurityRequirement(name = "bearerAuth")
public class ModeloController {

    private final ModeloService modeloService;

    public ModeloController(ModeloService modeloService) {
        this.modeloService = modeloService;
    }

    @GetMapping
    @Operation(summary = "Listar modelos", description = "Si se indica marca, filtra por las que la contienen")
    public List<ModeloResponse> listar(
            @Parameter(description = "Texto a buscar en la marca, por ejemplo 'nike'")
            @RequestParam(required = false) String marca) {
        return modeloService.listar(marca);
    }

    @GetMapping("/marcas")
    @Operation(summary = "Listar marcas", description = "Para rellenar el desplegable de marcas en la app")
    public List<String> marcas() {
        return modeloService.listarMarcas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Añadir un modelo al catálogo")
    public ModeloResponse crear(@Valid @RequestBody CrearModeloRequest request) {
        return modeloService.crear(request);
    }
}
