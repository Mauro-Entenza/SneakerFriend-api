package com.sneakerfriend.api.service;

import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.PublicacionRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CuentaService {

    private final UsuarioService usuarioService;
    private final AcuerdoService acuerdoService;
    private final PublicacionService publicacionService;
    private final PublicacionRepository publicacionRepository;
    private final FotoService fotoService;
    private final PasswordEncoder passwordEncoder;

    public CuentaService(UsuarioService usuarioService,
                         AcuerdoService acuerdoService,
                         PublicacionService publicacionService,
                         PublicacionRepository publicacionRepository,
                         FotoService fotoService,
                         PasswordEncoder passwordEncoder) {
        this.usuarioService = usuarioService;
        this.acuerdoService = acuerdoService;
        this.publicacionService = publicacionService;
        this.publicacionRepository = publicacionRepository;
        this.fotoService = fotoService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void eliminar(Long usuarioId, String password) {
        Usuario usuario = usuarioService.buscar(usuarioId);

        if (!passwordEncoder.matches(password, usuario.getPasswordHash())) {
            throw new ReglaNegocioException("La contraseña no es correcta");
        }

        acuerdoService.cancelarPorBaja(usuario);
        publicacionRepository.findByUsuarioIdOrderByFechaCreacionDesc(usuarioId)
                .forEach(publicacionService::cerrarYCancelarPropuestas);

        if (usuario.getFotoArchivo() != null) {
            fotoService.borrar(usuarioId);
        }
        usuario.anonimizar(passwordEncoder.encode(UUID.randomUUID().toString()));
    }
}
