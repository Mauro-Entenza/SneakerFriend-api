package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.PublicacionRequest;
import com.sneakerfriend.api.dto.PublicacionResponse;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.HistorialEstado;
import com.sneakerfriend.api.entity.ModeloCalzado;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ConflictoException;
import com.sneakerfriend.api.exception.PermisoDenegadoException;
import com.sneakerfriend.api.exception.RecursoNoEncontradoException;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.AcuerdoRepository;
import com.sneakerfriend.api.repository.HistorialEstadoRepository;
import com.sneakerfriend.api.repository.PublicacionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static com.sneakerfriend.api.repository.PublicacionSpecs.*;

@Service
public class PublicacionService {

    private final PublicacionRepository publicacionRepository;
    private final UsuarioService usuarioService;
    private final ModeloService modeloService;
    private final AcuerdoRepository acuerdoRepository;
    private final HistorialEstadoRepository historialRepository;

    public PublicacionService(PublicacionRepository publicacionRepository,
                              UsuarioService usuarioService,
                              ModeloService modeloService,
                              AcuerdoRepository acuerdoRepository,
                              HistorialEstadoRepository historialRepository) {
        this.publicacionRepository = publicacionRepository;
        this.usuarioService = usuarioService;
        this.modeloService = modeloService;
        this.acuerdoRepository = acuerdoRepository;
        this.historialRepository = historialRepository;
    }

    @Transactional
    public PublicacionResponse crear(Long usuarioId, PublicacionRequest req) {
        Usuario usuario = usuarioService.buscar(usuarioId);
        ModeloCalzado modelo = modeloService.buscar(req.modeloId());
        BigDecimal talla = normalizarTalla(req.talla());

        comprobarQueNoEstaDuplicada(usuarioId, modelo.getId(), talla, req.pie());

        Publicacion publicacion = new Publicacion(usuario, modelo, talla, req.pie(), limpiar(req.descripcion()));
        return PublicacionResponse.de(publicacionRepository.save(publicacion), usuarioId);
    }

    @Transactional(readOnly = true)
    public PublicacionResponse obtener(Long usuarioId, Long publicacionId) {
        return PublicacionResponse.de(buscar(publicacionId), usuarioId);
    }

    @Transactional(readOnly = true)
    public List<PublicacionResponse> listarMias(Long usuarioId) {
        return publicacionRepository.findByUsuarioIdOrderByFechaCreacionDesc(usuarioId).stream()
                .map(p -> PublicacionResponse.de(p, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PublicacionResponse> buscar(Long usuarioId, String marca, Long modeloId, BigDecimal talla, Pie pie) {
        Specification<Publicacion> filtros = Specification.allOf(
                conEstado(EstadoPublicacion.ACTIVA),
                deOtroUsuario(usuarioId),
                marcaContiene(marca),
                deModelo(modeloId),
                deTalla(talla == null ? null : normalizarTalla(talla)),
                dePie(pie));

        return publicacionRepository.findAll(filtros, Sort.by(Sort.Direction.DESC, "fechaCreacion")).stream()
                .map(p -> PublicacionResponse.de(p, usuarioId))
                .toList();
    }

    @Transactional
    public PublicacionResponse editar(Long usuarioId, Long publicacionId, PublicacionRequest req) {
        Publicacion publicacion = buscarPropia(usuarioId, publicacionId);

        if (publicacion.getEstado() != EstadoPublicacion.ACTIVA) {
            throw new ReglaNegocioException("Solo se pueden editar publicaciones activas");
        }

        ModeloCalzado modelo = modeloService.buscar(req.modeloId());
        BigDecimal talla = normalizarTalla(req.talla());

        boolean cambiaClave = !modelo.getId().equals(publicacion.getModelo().getId())
                || talla.compareTo(publicacion.getTalla()) != 0
                || req.pie() != publicacion.getPie();
        if (cambiaClave) {
            comprobarQueNoEstaDuplicada(usuarioId, modelo.getId(), talla, req.pie());
        }

        publicacion.setModelo(modelo);
        publicacion.setTalla(talla);
        publicacion.setPie(req.pie());
        publicacion.setDescripcion(limpiar(req.descripcion()));
        return PublicacionResponse.de(publicacion, usuarioId);
    }

    @Transactional
    public void cerrar(Long usuarioId, Long publicacionId) {
        Publicacion publicacion = buscarPropia(usuarioId, publicacionId);

        if (publicacion.getEstado() == EstadoPublicacion.EMPAREJADA) {
            throw new ReglaNegocioException(
                    "La publicación tiene un acuerdo en curso; cancela el acuerdo antes de cerrarla");
        }
        cerrarYCancelarPropuestas(publicacion);
    }

    public void cerrarYCancelarPropuestas(Publicacion publicacion) {
        if (publicacion.getEstado() == EstadoPublicacion.CERRADA) return;

        publicacion.setEstado(EstadoPublicacion.CERRADA);
        acuerdoRepository.buscarConPublicacion(publicacion.getId(), EstadoAcuerdo.PENDIENTE).forEach(acuerdo -> {
            acuerdo.setEstado(EstadoAcuerdo.CANCELADO);
            historialRepository.save(new HistorialEstado(acuerdo, publicacion.getUsuario(), EstadoAcuerdo.CANCELADO));
        });
    }

    @Transactional(readOnly = true)
    public List<PublicacionResponse> buscarCoincidencias(Long usuarioId, Long publicacionId) {
        Publicacion origen = buscarPropia(usuarioId, publicacionId);

        if (origen.getEstado() != EstadoPublicacion.ACTIVA) {
            return List.of();
        }

        return publicacionRepository.buscarCoincidencias(
                        origen.getModelo().getId(),
                        origen.getTalla(),
                        origen.getPie().contrario(),
                        usuarioId,
                        EstadoPublicacion.ACTIVA)
                .stream()
                .map(p -> PublicacionResponse.de(p, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public Publicacion buscar(Long publicacionId) {
        return publicacionRepository.findById(publicacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Publicación no encontrada"));
    }

    private Publicacion buscarPropia(Long usuarioId, Long publicacionId) {
        Publicacion publicacion = buscar(publicacionId);
        if (!publicacion.getUsuario().getId().equals(usuarioId)) {
            throw new PermisoDenegadoException("Esta publicación no es tuya");
        }
        return publicacion;
    }

    private void comprobarQueNoEstaDuplicada(Long usuarioId, Long modeloId, BigDecimal talla, Pie pie) {
        if (publicacionRepository.existsByUsuarioIdAndModeloIdAndTallaAndPieAndEstado(
                usuarioId, modeloId, talla, pie, EstadoPublicacion.ACTIVA)) {
            throw new ConflictoException("Ya tienes una publicación activa de ese modelo, talla y pie");
        }
    }

    private BigDecimal normalizarTalla(BigDecimal talla) {
        return talla.setScale(1, RoundingMode.HALF_UP);
    }

    private String limpiar(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }
}
