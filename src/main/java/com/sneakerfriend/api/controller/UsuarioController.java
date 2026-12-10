package com.sneakerfriend.api.controller;

import com.sneakerfriend.api.dto.ActualizarPerfilRequest;
import com.sneakerfriend.api.dto.EliminarCuentaRequest;
import com.sneakerfriend.api.dto.PerfilPublicoResponse;
import com.sneakerfriend.api.dto.UsuarioResponse;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.service.CuentaService;
import com.sneakerfriend.api.service.FotoService;
import com.sneakerfriend.api.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuarios", description = "Perfil propio y perfiles públicos")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final FotoService fotoService;
    private final CuentaService cuentaService;

    public UsuarioController(UsuarioService usuarioService, FotoService fotoService, CuentaService cuentaService) {
        this.usuarioService = usuarioService;
        this.fotoService = fotoService;
        this.cuentaService = cuentaService;
    }

    @GetMapping("/me")
    @Operation(summary = "Ver mi perfil")
    public UsuarioResponse miPerfil(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual) {
        return usuarioService.obtenerPerfil(actual.getId());
    }

    @PutMapping("/me")
    @Operation(summary = "Editar mi perfil", description = "Pie que necesito, talla habitual, ciudad y nombre")
    public UsuarioResponse actualizarPerfil(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                            @Valid @RequestBody ActualizarPerfilRequest request) {
        return usuarioService.actualizarPerfil(actual.getId(), request);
    }

    @PostMapping("/me/baja")
    @Operation(summary = "Eliminar mi cuenta",
            description = "Pide la contraseña. Cancela los acuerdos en curso, cierra las publicaciones y anonimiza "
                    + "los datos personales. 400 si la contraseña no es correcta o hay un acuerdo con el par ya comprado")
    public ResponseEntity<Void> eliminarCuenta(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                               @Valid @RequestBody EliminarCuentaRequest request) {
        cuentaService.eliminar(actual.getId(), request.password());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Ver el perfil público de otro usuario")
    public PerfilPublicoResponse perfilPublico(@PathVariable Long id) {
        return usuarioService.obtenerPerfilPublico(id);
    }

    @PostMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir o cambiar mi foto de perfil", description = "JPG o PNG, máximo 5 MB. Campo del formulario: foto")
    public UsuarioResponse subirFoto(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual,
                                     @RequestPart("foto") MultipartFile foto) {
        return fotoService.guardar(actual.getId(), foto);
    }

    @DeleteMapping("/me/foto")
    @Operation(summary = "Quitar mi foto de perfil")
    public UsuarioResponse borrarFoto(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual) {
        return fotoService.borrar(actual.getId());
    }

    @GetMapping("/{id}/foto")
    @Operation(summary = "Ver la foto de perfil de un usuario", description = "404 si no tiene foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        FotoService.Foto foto = fotoService.leer(id);
        return ResponseEntity.ok()
                .contentType(foto.tipo())
                .cacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePrivate())
                .body(foto.datos());
    }
}
