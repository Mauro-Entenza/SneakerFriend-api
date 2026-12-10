package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.ActualizarPerfilRequest;
import com.sneakerfriend.api.dto.PerfilPublicoResponse;
import com.sneakerfriend.api.dto.UsuarioResponse;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.RecursoNoEncontradoException;
import com.sneakerfriend.api.repository.AcuerdoRepository;
import com.sneakerfriend.api.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AcuerdoRepository acuerdoRepository;

    public UsuarioService(UsuarioRepository usuarioRepository, AcuerdoRepository acuerdoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.acuerdoRepository = acuerdoRepository;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPerfil(Long usuarioId) {
        return UsuarioResponse.de(buscar(usuarioId));
    }

    @Transactional
    public UsuarioResponse actualizarPerfil(Long usuarioId, ActualizarPerfilRequest req) {
        Usuario usuario = buscar(usuarioId);
        usuario.setNombre(req.nombre().trim());
        usuario.setPie(req.pie());
        usuario.setTallaHabitual(req.tallaHabitual());
        usuario.setCiudad(req.ciudad() == null || req.ciudad().isBlank() ? null : req.ciudad().trim());
        return UsuarioResponse.de(usuario);
    }

    @Transactional(readOnly = true)
    public PerfilPublicoResponse obtenerPerfilPublico(Long usuarioId) {
        Usuario usuario = buscar(usuarioId);
        long finalizados = acuerdoRepository.contarPorUsuarioYEstado(usuarioId, EstadoAcuerdo.FINALIZADO);
        return PerfilPublicoResponse.de(usuario, finalizados);
    }

    @Transactional(readOnly = true)
    public Usuario buscar(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}
