package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.UsuarioResponse;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.RecursoNoEncontradoException;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class FotoService {

    private static final Logger log = LoggerFactory.getLogger(FotoService.class);

    public record Foto(byte[] datos, MediaType tipo) {
    }

    private final Path directorio;
    private final UsuarioService usuarioService;

    public FotoService(@Value("${app.fotos.directorio}") String directorio, UsuarioService usuarioService) {
        this.directorio = Paths.get(directorio).toAbsolutePath().normalize();
        this.usuarioService = usuarioService;
        try {
            Files.createDirectories(this.directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede crear la carpeta de fotos " + this.directorio, e);
        }
    }

    @Transactional
    public UsuarioResponse guardar(Long usuarioId, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("Selecciona una imagen");
        }

        String extension = extensionDe(archivo.getContentType());
        byte[] bytes = leer(archivo);

        if (!esImagen(bytes)) {
            throw new ReglaNegocioException("El archivo no es una imagen válida");
        }

        Usuario usuario = usuarioService.buscar(usuarioId);
        String nombre = usuarioId + "-" + UUID.randomUUID() + "." + extension;
        escribir(nombre, bytes);

        String anterior = usuario.getFotoArchivo();
        usuario.cambiarFoto(nombre);
        borrarArchivo(anterior);

        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public UsuarioResponse borrar(Long usuarioId) {
        Usuario usuario = usuarioService.buscar(usuarioId);
        String anterior = usuario.getFotoArchivo();
        usuario.cambiarFoto(null);
        borrarArchivo(anterior);
        return UsuarioResponse.de(usuario);
    }

    @Transactional(readOnly = true)
    public Foto leer(Long usuarioId) {
        Usuario usuario = usuarioService.buscar(usuarioId);
        String nombre = usuario.getFotoArchivo();
        if (nombre == null) {
            throw new RecursoNoEncontradoException("Este usuario no tiene foto");
        }
        Path ruta = rutaSegura(nombre);
        if (!Files.exists(ruta)) {
            throw new RecursoNoEncontradoException("No se encuentra la foto");
        }
        try {
            MediaType tipo = nombre.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
            return new Foto(Files.readAllBytes(ruta), tipo);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private String extensionDe(String tipo) {
        if (MediaType.IMAGE_JPEG_VALUE.equals(tipo)) return "jpg";
        if (MediaType.IMAGE_PNG_VALUE.equals(tipo)) return "png";
        throw new ReglaNegocioException("La foto debe ser JPG o PNG");
    }

    private boolean esImagen(byte[] bytes) {
        try {
            return ImageIO.read(new ByteArrayInputStream(bytes)) != null;
        } catch (IOException e) {
            return false;
        }
    }

    private byte[] leer(MultipartFile archivo) {
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void escribir(String nombre, byte[] bytes) {
        try {
            Files.write(rutaSegura(nombre), bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void borrarArchivo(String nombre) {
        if (nombre == null) return;
        try {
            Files.deleteIfExists(rutaSegura(nombre));
        } catch (IOException e) {
            log.warn("No se pudo borrar la foto {}", nombre, e);
        }
    }

    private Path rutaSegura(String nombre) {
        Path ruta = directorio.resolve(nombre).normalize();
        if (!ruta.startsWith(directorio)) {
            throw new ReglaNegocioException("Nombre de archivo no válido");
        }
        return ruta;
    }
}
