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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PublicacionFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void emparejamientoCompleto() throws Exception {
        String ana = registrar("Ana", "ana.pub@mail.com");
        String beto = registrar("Beto", "beto.pub@mail.com");
        String carla = registrar("Carla", "carla.pub@mail.com");

        long modeloId = id(con(ana, post("/api/modelos"), """
                {"marca":"MarcaTest","modelo":"Runner X"}""")
                .andExpect(status().isCreated()));

        con(ana, post("/api/modelos"), """
                {"marca":"marcatest","modelo":"runner x"}""")
                .andExpect(status().isConflict());

        long pubAna = crearPublicacion(ana, modeloId, "42.5", "IZQUIERDO");
        long pubBeto = crearPublicacion(beto, modeloId, "42.5", "DERECHO");
        crearPublicacion(carla, modeloId, "43", "DERECHO");

        con(ana, post("/api/publicaciones"), cuerpoPublicacion(modeloId, "42.5", "IZQUIERDO"))
                .andExpect(status().isConflict());

        con(ana, get("/api/publicaciones/" + pubAna + "/coincidencias"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pubBeto))
                .andExpect(jsonPath("$[0].autor.nombre").value("Beto"))
                .andExpect(jsonPath("$[0].propia").value(false));

        con(beto, get("/api/publicaciones/" + pubAna + "/coincidencias"), null)
                .andExpect(status().isForbidden());

        con(beto, put("/api/publicaciones/" + pubAna), cuerpoPublicacion(modeloId, "40", "IZQUIERDO"))
                .andExpect(status().isForbidden());

        con(carla, get("/api/publicaciones?marca=marcatest&pie=IZQUIERDO"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(pubAna));

        con(ana, get("/api/publicaciones/mias"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].propia").value(true));

        con(beto, delete("/api/publicaciones/" + pubBeto), null)
                .andExpect(status().isNoContent());

        con(ana, get("/api/publicaciones/" + pubAna + "/coincidencias"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        con(beto, put("/api/publicaciones/" + pubBeto), cuerpoPublicacion(modeloId, "42.5", "DERECHO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publicacionConTallaFueraDeRango_devuelve400() throws Exception {
        String token = registrar("Dani", "dani.pub@mail.com");
        con(token, post("/api/publicaciones"), cuerpoPublicacion(1L, "80", "DERECHO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publicacionInexistente_devuelve404() throws Exception {
        String token = registrar("Eva", "eva.pub@mail.com");
        con(token, get("/api/publicaciones/999999"), null)
                .andExpect(status().isNotFound());
    }

    private String registrar(String nombre, String email) throws Exception {
        String json = """
                {"nombre":"%s","email":"%s","password":"secreta123","aceptaPrivacidad":true}
                """.formatted(nombre, email);
        String respuesta = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("token").asText();
    }

    private long crearPublicacion(String token, long modeloId, String talla, String pie) throws Exception {
        return id(con(token, post("/api/publicaciones"), cuerpoPublicacion(modeloId, talla, pie))
                .andExpect(status().isCreated()));
    }

    private String cuerpoPublicacion(long modeloId, String talla, String pie) {
        return """
                {"modeloId":%d,"talla":%s,"pie":"%s"}""".formatted(modeloId, talla, pie);
    }

    private ResultActions con(String token,
                              org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder peticion,
                              String cuerpo) throws Exception {
        peticion.header("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mockMvc.perform(peticion);
    }

    private long id(ResultActions resultado) throws Exception {
        JsonNode nodo = objectMapper.readTree(resultado.andReturn().getResponse().getContentAsString());
        return nodo.get("id").asLong();
    }
}
