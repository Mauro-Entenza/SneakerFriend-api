package com.sneakerfriend.api.controller;

import com.sneakerfriend.api.dto.ChatResumenResponse;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/chats")
@Tag(name = "Chat", description = "Mensajes entre los dos participantes de un acuerdo")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    @Operation(summary = "Mis chats",
            description = "Una conversación por acuerdo, con el último mensaje y los no leídos, de la más reciente a la más antigua. "
                    + "La app la consulta cada poco para mostrar avisos de mensajes nuevos.")
    public List<ChatResumenResponse> listar(@Parameter(hidden = true) @AuthenticationPrincipal Usuario actual) {
        return chatService.listar(actual.getId());
    }
}
