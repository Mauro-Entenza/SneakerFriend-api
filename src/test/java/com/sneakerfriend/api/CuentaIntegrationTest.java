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

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CuentaIntegrationTest {

    private static final String PASSWORD = "secreta123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void eliminarCuenta_cancelaAcuerdosCierraPublicacionesYAnonimiza() throws Exception {
        String hugo = registrar("Hugo", "hugo.baja@mail.com");
        String irene = registrar("Irene", "irene.baja@mail.com");
        String javi = registrar("Javi", "javi.baja@mail.com");

        long modelo = crearModelo(hugo, "BajaTest", "Modelo A");
        long pubHugo = crearPublicacion(hugo, modelo, "43", "IZQUIERDO");
        long pubHugo2 = crearPublicacion(hugo, modelo, "44", "IZQUIERDO");
        long pubIrene = crearPublicacion(irene, modelo, "43", "DERECHO");
        long pubJavi = crearPublicacion(javi, modelo, "44", "DERECHO");

        long conIrene = json(con(irene, post("/api/acuerdos"), proponer(pubIrene, pubHugo))
                .andExpect(status().isCreated())).get("id").asLong();
        con(hugo, patch("/api/acuerdos/" + conIrene + "/estado"), "{\"estado\":\"ACEPTADO\"}")
                .andExpect(status().isOk());
        long conJavi = json(con(javi, post("/api/acuerdos"), proponer(pubJavi, pubHugo2))
                .andExpect(status().isCreated())).get("id").asLong();

        con(hugo, post("/api/usuarios/me/baja"), baja("otra"))
                .andExpect(status().isBadRequest());
        con(hugo, get("/api/usuarios/me"), null).andExpect(status().isOk());

        con(hugo, post("/api/usuarios/me/baja"), baja("")).andExpect(status().isBadRequest());

        con(hugo, post("/api/usuarios/me/baja"), baja(PASSWORD)).andExpect(status().isNoContent());

        con(hugo, get("/api/usuarios/me"), null).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hugo.baja@mail.com\",\"password\":\"%s\"}".formatted(PASSWORD)))
                .andExpect(status().isUnauthorized());

        con(irene, get("/api/acuerdos/" + conIrene), null)
                .andExpect(jsonPath("$.estado").value("CANCELADO"))
                .andExpect(jsonPath("$.otroUsuario.nombre").value("Usuario eliminado"))
                .andExpect(jsonPath("$.otroUsuario.email").value(nullValue()))
                .andExpect(jsonPath("$.otroUsuario.ciudad").value(nullValue()))
                .andExpect(jsonPath("$.otroUsuario.fotoUrl").value(nullValue()));
        con(irene, get("/api/publicaciones/" + pubIrene), null).andExpect(jsonPath("$.estado").value("ACTIVA"));

        con(javi, get("/api/acuerdos/" + conJavi), null).andExpect(jsonPath("$.estado").value("CANCELADO"));

        con(irene, get("/api/publicaciones/" + pubHugo), null).andExpect(jsonPath("$.estado").value("CERRADA"));
        con(javi, get("/api/publicaciones/" + pubHugo2), null).andExpect(jsonPath("$.estado").value("CERRADA"));

        registrar("Hugo", "hugo.baja@mail.com");
    }

    @Test
    void eliminarCuenta_conElParYaComprado_noSePermite() throws Exception {
        String kike = registrar("Kike", "kike.baja@mail.com");
        String lara = registrar("Lara", "lara.baja@mail.com");

        long modelo = crearModelo(kike, "BajaTest", "Modelo B");
        long pubKike = crearPublicacion(kike, modelo, "39", "DERECHO");
        long pubLara = crearPublicacion(lara, modelo, "39", "IZQUIERDO");

        long id = json(con(kike, post("/api/acuerdos"), proponer(pubKike, pubLara))
                .andExpect(status().isCreated())).get("id").asLong();
        con(lara, patch("/api/acuerdos/" + id + "/estado"), "{\"estado\":\"ACEPTADO\"}").andExpect(status().isOk());
        con(lara, patch("/api/acuerdos/" + id + "/estado"), "{\"estado\":\"COMPRADO\"}").andExpect(status().isOk());

        con(kike, post("/api/usuarios/me/baja"), baja(PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());

        con(kike, get("/api/usuarios/me"), null).andExpect(status().isOk());
        con(lara, get("/api/acuerdos/" + id), null).andExpect(jsonPath("$.estado").value("COMPRADO"));
    }

    private String baja(String password) {
        return "{\"password\":\"%s\"}".formatted(password);
    }

    private String registrar(String nombre, String email) throws Exception {
        String cuerpo = """
                {"nombre":"%s","email":"%s","password":"%s","aceptaPrivacidad":true}
                """.formatted(nombre, email, PASSWORD);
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
