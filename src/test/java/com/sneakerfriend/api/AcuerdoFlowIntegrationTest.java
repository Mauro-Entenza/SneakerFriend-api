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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AcuerdoFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void cicloCompletoDeUnAcuerdo() throws Exception {
        String ana = registrar("Ana", "ana.acu@mail.com");
        String beto = registrar("Beto", "beto.acu@mail.com");
        String carla = registrar("Carla", "carla.acu@mail.com");

        long modelo = crearModelo(ana, "AcuTest", "Modelo A");
        long pubAna = crearPublicacion(ana, modelo, "41", "IZQUIERDO");
        long pubBeto = crearPublicacion(beto, modelo, "41", "DERECHO");
        long pubBetoOtraTalla = crearPublicacion(beto, modelo, "39", "DERECHO");
        long pubCarla = crearPublicacion(carla, modelo, "41", "DERECHO");

        JsonNode acuerdoBeto = json(con(beto, post("/api/acuerdos"), proponer(pubBeto, pubAna))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.miPie").value("DERECHO"))
                .andExpect(jsonPath("$.propuestoPorMi").value(true))
                .andExpect(jsonPath("$.accionesDisponibles", contains("CANCELADO")))
                .andExpect(jsonPath("$.otroUsuario.email").value(nullValue())));
        long idBeto = acuerdoBeto.get("id").asLong();
        long anaId = acuerdoBeto.get("otroUsuario").get("id").asLong();

        con(beto, post("/api/acuerdos"), proponer(pubBeto, pubAna)).andExpect(status().isConflict());

        con(beto, post("/api/acuerdos"), proponer(pubBetoOtraTalla, pubAna)).andExpect(status().isBadRequest());

        con(beto, post("/api/acuerdos"), proponer(pubCarla, pubAna)).andExpect(status().isForbidden());

        long idCarla = json(con(carla, post("/api/acuerdos"), proponer(pubCarla, pubAna))
                .andExpect(status().isCreated())).get("id").asLong();

        con(ana, get("/api/acuerdos"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].accionesDisponibles", containsInAnyOrder("ACEPTADO", "RECHAZADO")));

        con(beto, patch("/api/acuerdos/" + idBeto + "/estado"), estado("ACEPTADO"))
                .andExpect(status().isForbidden());

        con(ana, patch("/api/acuerdos/" + idBeto + "/estado"), estado("ACEPTADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ACEPTADO"))
                .andExpect(jsonPath("$.otroUsuario.email").value("beto.acu@mail.com"));

        con(carla, get("/api/acuerdos/" + idCarla), null)
                .andExpect(jsonPath("$.estado").value("CANCELADO"))
                .andExpect(jsonPath("$.chatAbierto").value(false));

        con(ana, get("/api/publicaciones/" + pubAna), null).andExpect(jsonPath("$.estado").value("EMPAREJADA"));
        con(beto, get("/api/publicaciones/" + pubBeto), null).andExpect(jsonPath("$.estado").value("EMPAREJADA"));
        con(carla, get("/api/publicaciones/" + pubCarla), null).andExpect(jsonPath("$.estado").value("ACTIVA"));

        con(ana, post("/api/acuerdos/" + idBeto + "/mensajes"), "{\"texto\":\"Hola Beto, ¿compras tú el par?\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.propio").value(true));

        con(beto, get("/api/acuerdos/" + idBeto), null).andExpect(jsonPath("$.mensajesSinLeer").value(1));

        con(beto, get("/api/acuerdos/" + idBeto + "/mensajes"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].propio").value(false))
                .andExpect(jsonPath("$[0].emisorNombre").value("Ana"));

        con(beto, get("/api/acuerdos/" + idBeto), null).andExpect(jsonPath("$.mensajesSinLeer").value(0));

        con(ana, get("/api/acuerdos/" + idBeto + "/mensajes"), null).andExpect(jsonPath("$[0].leido").value(true));

        con(carla, get("/api/acuerdos/" + idBeto + "/mensajes"), null).andExpect(status().isForbidden());

        con(beto, post("/api/acuerdos/" + idBeto + "/mensajes"), "{\"texto\":\"   \"}")
                .andExpect(status().isBadRequest());

        con(beto, patch("/api/acuerdos/" + idBeto + "/estado"), estado("COMPRADO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("COMPRADO"));

        con(ana, patch("/api/acuerdos/" + idBeto + "/estado"), estado("CANCELADO"))
                .andExpect(status().isBadRequest());

        con(ana, patch("/api/acuerdos/" + idBeto + "/estado"), estado("ENTREGADO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("ENTREGADO"));

        con(ana, patch("/api/acuerdos/" + idBeto + "/estado"), estado("FINALIZADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADO"))
                .andExpect(jsonPath("$.confirmacionFinal.yo").value(true))
                .andExpect(jsonPath("$.confirmacionFinal.otro").value(false))
                .andExpect(jsonPath("$.accionesDisponibles", hasSize(0)));

        con(ana, patch("/api/acuerdos/" + idBeto + "/estado"), estado("FINALIZADO"))
                .andExpect(status().isBadRequest());

        con(beto, patch("/api/acuerdos/" + idBeto + "/estado"), estado("FINALIZADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FINALIZADO"))
                .andExpect(jsonPath("$.chatAbierto").value(false));

        con(ana, post("/api/acuerdos/" + idBeto + "/mensajes"), "{\"texto\":\"¡Gracias!\"}")
                .andExpect(status().isBadRequest());

        con(ana, get("/api/acuerdos/" + idBeto + "/historial"), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].estado",
                        contains("PENDIENTE", "ACEPTADO", "COMPRADO", "ENTREGADO", "FINALIZADO")));

        con(ana, get("/api/publicaciones/" + pubAna), null).andExpect(jsonPath("$.estado").value("CERRADA"));

        con(beto, get("/api/usuarios/" + anaId), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acuerdosFinalizados").value(1));
    }

    @Test
    void cancelarUnAcuerdoAceptado_reactivaLasPublicaciones() throws Exception {
        String dani = registrar("Dani", "dani.acu@mail.com");
        String eli = registrar("Eli", "eli.acu@mail.com");

        long modelo = crearModelo(dani, "AcuTest", "Modelo B");
        long pubDani = crearPublicacion(dani, modelo, "38", "DERECHO");
        long pubEli = crearPublicacion(eli, modelo, "38", "IZQUIERDO");

        long id = json(con(dani, post("/api/acuerdos"), proponer(pubDani, pubEli))
                .andExpect(status().isCreated())).get("id").asLong();

        con(eli, patch("/api/acuerdos/" + id + "/estado"), estado("CANCELADO")).andExpect(status().isForbidden());

        con(eli, patch("/api/acuerdos/" + id + "/estado"), estado("ACEPTADO")).andExpect(status().isOk());

        con(dani, delete("/api/publicaciones/" + pubDani), null).andExpect(status().isBadRequest());

        con(dani, patch("/api/acuerdos/" + id + "/estado"), estado("CANCELADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("CANCELADO"));

        con(dani, get("/api/publicaciones/" + pubDani), null).andExpect(jsonPath("$.estado").value("ACTIVA"));
        con(eli, get("/api/publicaciones/" + pubEli), null).andExpect(jsonPath("$.estado").value("ACTIVA"));

        con(eli, post("/api/acuerdos"), proponer(pubEli, pubDani)).andExpect(status().isCreated());
    }

    @Test
    void cerrarUnaPublicacion_cancelaSusPropuestasPendientes() throws Exception {
        String fran = registrar("Fran", "fran.acu@mail.com");
        String gema = registrar("Gema", "gema.acu@mail.com");

        long modelo = crearModelo(fran, "AcuTest", "Modelo C");
        long pubFran = crearPublicacion(fran, modelo, "40", "IZQUIERDO");
        long pubGema = crearPublicacion(gema, modelo, "40", "DERECHO");

        long id = json(con(gema, post("/api/acuerdos"), proponer(pubGema, pubFran))
                .andExpect(status().isCreated())).get("id").asLong();

        con(fran, delete("/api/publicaciones/" + pubFran), null).andExpect(status().isNoContent());

        con(gema, get("/api/acuerdos/" + id), null)
                .andExpect(jsonPath("$.estado").value("CANCELADO"))
                .andExpect(jsonPath("$.accionesDisponibles", hasSize(0)));
        con(gema, get("/api/publicaciones/" + pubGema), null).andExpect(jsonPath("$.estado").value("ACTIVA"));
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
        String cuerpo = "{\"marca\":\"%s\",\"modelo\":\"%s\"}".formatted(marca, modelo);
        return json(con(token, post("/api/modelos"), cuerpo).andExpect(status().isCreated())).get("id").asLong();
    }

    private long crearPublicacion(String token, long modeloId, String talla, String pie) throws Exception {
        String cuerpo = "{\"modeloId\":%d,\"talla\":%s,\"pie\":\"%s\"}".formatted(modeloId, talla, pie);
        return json(con(token, post("/api/publicaciones"), cuerpo).andExpect(status().isCreated())).get("id").asLong();
    }

    private String proponer(long propia, long ajena) {
        return "{\"publicacionPropiaId\":%d,\"publicacionAjenaId\":%d}".formatted(propia, ajena);
    }

    private String estado(String estado) {
        return "{\"estado\":\"%s\"}".formatted(estado);
    }

    private ResultActions con(String token, MockHttpServletRequestBuilder peticion, String cuerpo) throws Exception {
        peticion.header("Authorization", "Bearer " + token);
        if (cuerpo != null) {
            peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mockMvc.perform(peticion);
    }

    private JsonNode json(ResultActions resultado) throws Exception {
        return objectMapper.readTree(resultado.andReturn().getResponse().getContentAsString());
    }
}
