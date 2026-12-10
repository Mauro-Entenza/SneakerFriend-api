package com.sneakerfriend.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ChatsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void listaDeChatsConUltimoMensajeYNoLeidos() throws Exception {
        String ana = registrar("Ana", "ana.chat@mail.com");
        String beto = registrar("Beto", "beto.chat@mail.com");
        String carla = registrar("Carla", "carla.chat@mail.com");

        long modelo = crearModelo(ana, "ChatTest", "Modelo C");
        long pubAna = crearPublicacion(ana, modelo, "40", "IZQUIERDO");
        long pubBeto = crearPublicacion(beto, modelo, "40", "DERECHO");
        long pubCarla = crearPublicacion(carla, modelo, "40", "DERECHO");

        long conBeto = id(con(beto, post("/api/acuerdos"), proponer(pubBeto, pubAna)));
        id(con(carla, post("/api/acuerdos"), proponer(pubCarla, pubAna)));

        con(ana, get("/api/chats"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].ultimoMensaje").value(nullValue()))
                .andExpect(jsonPath("$[0].mensajesSinLeer").value(0));

        con(beto, post("/api/acuerdos/" + conBeto + "/mensajes"), "{\"texto\":\"Hola Ana\"}").andExpect(status().isCreated());
        con(beto, post("/api/acuerdos/" + conBeto + "/mensajes"), "{\"texto\":\"¿Compramos el par?\"}").andExpect(status().isCreated());

        con(ana, get("/api/chats"), null)
                .andExpect(jsonPath("$[0].acuerdoId").value(conBeto))
                .andExpect(jsonPath("$[0].otroUsuario.nombre").value("Beto"))
                .andExpect(jsonPath("$[0].mensajesSinLeer").value(2))
                .andExpect(jsonPath("$[0].ultimoMensaje.texto").value("¿Compramos el par?"))
                .andExpect(jsonPath("$[0].ultimoMensaje.propio").value(false))
                .andExpect(jsonPath("$[0].modelo.marca").value("ChatTest"));

        con(beto, get("/api/chats"), null)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].ultimoMensaje.propio").value(true))
                .andExpect(jsonPath("$[0].mensajesSinLeer").value(0));

        con(ana, get("/api/acuerdos/" + conBeto + "/mensajes"), null).andExpect(status().isOk());
        con(ana, get("/api/chats"), null).andExpect(jsonPath("$[0].mensajesSinLeer").value(0));

        con(ana, patch("/api/acuerdos/" + conBeto + "/estado"), "{\"estado\":\"ACEPTADO\"}").andExpect(status().isOk());
        con(ana, get("/api/chats"), null)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].acuerdoId").value(conBeto));
        con(carla, get("/api/chats"), null).andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/chats")).andExpect(status().isUnauthorized());
    }

    private String registrar(String nombre, String email) throws Exception {
        String cuerpo = """
                {"nombre":"%s","email":"%s","password":"secreta123","aceptaPrivacidad":true}
                """.formatted(nombre, email);
        return json(mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())).get("token").asText();
    }

    private long crearModelo(String token, String marca, String modelo) throws Exception {
        return id(con(token, post("/api/modelos"), "{\"marca\":\"%s\",\"modelo\":\"%s\"}".formatted(marca, modelo)));
    }

    private long crearPublicacion(String token, long modeloId, String talla, String pie) throws Exception {
        return id(con(token, post("/api/publicaciones"),
                "{\"modeloId\":%d,\"talla\":%s,\"pie\":\"%s\"}".formatted(modeloId, talla, pie)));
    }

    private String proponer(long propia, long ajena) {
        return "{\"publicacionPropiaId\":%d,\"publicacionAjenaId\":%d}".formatted(propia, ajena);
    }

    private ResultActions con(String token, MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
        peticion.header("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mockMvc.perform(peticion);
    }

    private long id(ResultActions resultado) throws Exception {
        return json(resultado.andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode json(ResultActions resultado) throws Exception {
        return objectMapper.readTree(resultado.andReturn().getResponse().getContentAsString());
    }
}
