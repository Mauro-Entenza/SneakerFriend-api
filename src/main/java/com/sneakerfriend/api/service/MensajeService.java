package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.EnviarMensajeRequest;
import com.sneakerfriend.api.dto.MensajeResponse;
import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.Mensaje;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.MensajeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MensajeService {

    private final MensajeRepository mensajeRepository;
    private final AcuerdoService acuerdoService;
    private final UsuarioService usuarioService;

    public MensajeService(MensajeRepository mensajeRepository,
                          AcuerdoService acuerdoService,
                          UsuarioService usuarioService) {
        this.mensajeRepository = mensajeRepository;
        this.acuerdoService = acuerdoService;
        this.usuarioService = usuarioService;
    }

    @Transactional
    public List<MensajeResponse> listar(Long usuarioId, Long acuerdoId) {
        acuerdoService.buscarParticipando(usuarioId, acuerdoId);
        mensajeRepository.marcarComoLeidos(acuerdoId, usuarioId);

        return mensajeRepository.findByAcuerdoIdOrderByFechaEnvioAsc(acuerdoId).stream()
                .map(m -> MensajeResponse.de(m, usuarioId))
                .toList();
    }

    @Transactional
    public MensajeResponse enviar(Long usuarioId, Long acuerdoId, EnviarMensajeRequest req) {
        Acuerdo acuerdo = acuerdoService.buscarParticipando(usuarioId, acuerdoId);

        if (!acuerdo.chatAbierto()) {
            throw new ReglaNegocioException("El acuerdo ha terminado; el chat es de solo lectura");
        }

        Usuario yo = usuarioService.buscar(usuarioId);
        Mensaje mensaje = mensajeRepository.save(new Mensaje(acuerdo, yo, req.texto().trim()));
        return MensajeResponse.de(mensaje, usuarioId);
    }
}
