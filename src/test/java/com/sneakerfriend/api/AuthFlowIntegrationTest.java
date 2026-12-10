package com.sneakerfriend.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registroLoginYPerfil() throws Exception {
        String registro = """
                {"nombre":"Luis","email":"luis@mail.com","password":"secreta123","aceptaPrivacidad":true}
                """;

        String cuerpo = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = leerToken(cuerpo);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/usuarios/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("luis@mail.com"))
                .andExpect(jsonPath("$.perfilCompleto").value(false));

        mockMvc.perform(put("/api/usuarios/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Luis","pie":"IZQUIERDO","tallaHabitual":42.5,"ciudad":"Zaragoza"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pie").value("IZQUIERDO"))
                .andExpect(jsonPath("$.perfilCompleto").value(true));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"luis@mail.com","password":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"LUIS@mail.com","password":"secreta123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void registroConDatosNoValidos_devuelve400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","email":"no-es-email","password":"123","aceptaPrivacidad":false}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private String leerToken(String json) throws Exception {
        JsonNode nodo = objectMapper.readTree(json);
        return nodo.get("token").asText();
    }
}
