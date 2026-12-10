package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.ChatResumenResponse;
import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.Mensaje;
import com.sneakerfriend.api.repository.AcuerdoRepository;
import com.sneakerfriend.api.repository.MensajeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class ChatService {

    private final AcuerdoRepository acuerdoRepository;
    private final MensajeRepository mensajeRepository;

    public ChatService(AcuerdoRepository acuerdoRepository, MensajeRepository mensajeRepository) {
        this.acuerdoRepository = acuerdoRepository;
        this.mensajeRepository = mensajeRepository;
    }

    @Transactional(readOnly = true)
    public List<ChatResumenResponse> listar(Long usuarioId) {
        return acuerdoRepository.buscarDeUsuario(usuarioId).stream()
                .map(acuerdo -> resumen(acuerdo, usuarioId))
                .filter(chat -> chat.chatAbierto() || chat.ultimoMensaje() != null)
                .sorted(Comparator.comparing(ChatResumenResponse::fechaActividad,
                        Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder())))
                .toList();
    }

    private ChatResumenResponse resumen(Acuerdo acuerdo, Long usuarioId) {
        Mensaje ultimo = mensajeRepository.findFirstByAcuerdoIdOrderByFechaEnvioDescIdDesc(acuerdo.getId()).orElse(null);
        long sinLeer = mensajeRepository.countByAcuerdoIdAndEmisorIdNotAndLeidoFalse(acuerdo.getId(), usuarioId);
        return ChatResumenResponse.de(acuerdo, usuarioId, ultimo, sinLeer);
    }
}
