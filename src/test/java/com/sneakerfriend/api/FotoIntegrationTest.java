package com.sneakerfriend.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FotoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void cicloDeLaFotoDePerfil() throws Exception {
        String token = registrar("Fátima", "fatima.foto@mail.com");
        String otro = registrar("Gonzalo", "gonzalo.foto@mail.com");
        long id = idDe(token);

        mockMvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.fotoUrl").value(nullValue()));
        mockMvc.perform(get("/api/usuarios/" + id + "/foto").header("Authorization", "Bearer " + otro))
                .andExpect(status().isNotFound());

        MockMultipartFile png = new MockMultipartFile("foto", "yo.png", "image/png", imagen("png"));
        mockMvc.perform(multipart("/api/usuarios/me/foto").file(png).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl", startsWith("api/usuarios/" + id + "/foto?v=")));

        mockMvc.perform(get("/api/usuarios/" + id + "/foto").header("Authorization", "Bearer " + otro))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        MockMultipartFile jpg = new MockMultipartFile("foto", "yo.jpg", "image/jpeg", imagen("jpg"));
        mockMvc.perform(multipart("/api/usuarios/me/foto").file(jpg).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/usuarios/" + id + "/foto").header("Authorization", "Bearer " + otro))
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));

        MockMultipartFile falsa = new MockMultipartFile("foto", "virus.png", "image/png", "no soy una imagen".getBytes());
        mockMvc.perform(multipart("/api/usuarios/me/foto").file(falsa).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        MockMultipartFile texto = new MockMultipartFile("foto", "nota.txt", "text/plain", "hola".getBytes());
        mockMvc.perform(multipart("/api/usuarios/me/foto").file(texto).header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/usuarios/me/foto").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnsupportedMediaType());

        mockMvc.perform(multipart("/api/usuarios/me/foto").file(png))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(delete("/api/usuarios/me/foto").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").value(nullValue()));
        mockMvc.perform(get("/api/usuarios/" + id + "/foto").header("Authorization", "Bearer " + otro))
                .andExpect(status().isNotFound());
    }

    private byte[] imagen(String formato) throws Exception {
        BufferedImage img = new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, 20, 20);
        g.dispose();
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(img, formato, salida);
        return salida.toByteArray();
    }

    private String registrar(String nombre, String email) throws Exception {
        String cuerpo = """
                {"nombre":"%s","email":"%s","password":"secreta123","aceptaPrivacidad":true}
                """.formatted(nombre, email);
        String respuesta = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("token").asText();
    }

    private long idDe(String token) throws Exception {
        String respuesta = mockMvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(respuesta).get("id").asLong();
    }
}
