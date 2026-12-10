package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.AcuerdoResponse;
import com.sneakerfriend.api.dto.HistorialResponse;
import com.sneakerfriend.api.dto.ProponerAcuerdoRequest;
import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.HistorialEstado;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ConflictoException;
import com.sneakerfriend.api.exception.PermisoDenegadoException;
import com.sneakerfriend.api.exception.RecursoNoEncontradoException;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.AcuerdoRepository;
import com.sneakerfriend.api.repository.HistorialEstadoRepository;
import com.sneakerfriend.api.repository.MensajeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static com.sneakerfriend.api.entity.EstadoAcuerdo.*;

@Service
public class AcuerdoService {

    private static final Set<EstadoAcuerdo> EN_CURSO = EnumSet.of(PENDIENTE, ACEPTADO, COMPRADO, ENTREGADO);

    private final AcuerdoRepository acuerdoRepository;
    private final HistorialEstadoRepository historialRepository;
    private final MensajeRepository mensajeRepository;
    private final PublicacionService publicacionService;
    private final UsuarioService usuarioService;

    public AcuerdoService(AcuerdoRepository acuerdoRepository,
                          HistorialEstadoRepository historialRepository,
                          MensajeRepository mensajeRepository,
                          PublicacionService publicacionService,
                          UsuarioService usuarioService) {
        this.acuerdoRepository = acuerdoRepository;
        this.historialRepository = historialRepository;
        this.mensajeRepository = mensajeRepository;
        this.publicacionService = publicacionService;
        this.usuarioService = usuarioService;
    }

    @Transactional
    public AcuerdoResponse proponer(Long usuarioId, ProponerAcuerdoRequest req) {
        Publicacion propia = publicacionService.buscar(req.publicacionPropiaId());
        Publicacion ajena = publicacionService.buscar(req.publicacionAjenaId());

        if (!propia.getUsuario().getId().equals(usuarioId)) {
            throw new PermisoDenegadoException("La publicación propia indicada no es tuya");
        }
        if (ajena.getUsuario().getId().equals(usuarioId)) {
            throw new ReglaNegocioException("No puedes proponerte un acuerdo a ti mismo");
        }
        if (propia.getEstado() != EstadoPublicacion.ACTIVA || ajena.getEstado() != EstadoPublicacion.ACTIVA) {
            throw new ReglaNegocioException("Las dos publicaciones tienen que estar activas");
        }
        if (!sonCompatibles(propia, ajena)) {
            throw new ReglaNegocioException(
                    "Las publicaciones no son compatibles: deben ser del mismo modelo y talla y de pies contrarios");
        }

        Publicacion izquierda = propia.getPie() == Pie.IZQUIERDO ? propia : ajena;
        Publicacion derecha = izquierda == propia ? ajena : propia;

        if (acuerdoRepository.existsByPublicacionIzquierdaIdAndPublicacionDerechaIdAndEstadoIn(
                izquierda.getId(), derecha.getId(), EN_CURSO)) {
            throw new ConflictoException("Ya hay un acuerdo en curso entre estas dos publicaciones");
        }

        Usuario yo = usuarioService.buscar(usuarioId);
        Acuerdo acuerdo = acuerdoRepository.save(new Acuerdo(izquierda, derecha, yo));
        historialRepository.save(new HistorialEstado(acuerdo, yo, PENDIENTE));

        return respuesta(acuerdo, usuarioId);
    }

    @Transactional(readOnly = true)
    public List<AcuerdoResponse> listarMios(Long usuarioId) {
        return acuerdoRepository.buscarDeUsuario(usuarioId).stream()
                .map(a -> respuesta(a, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public AcuerdoResponse obtener(Long usuarioId, Long acuerdoId) {
        return respuesta(buscarParticipando(usuarioId, acuerdoId), usuarioId);
    }

    @Transactional(readOnly = true)
    public List<HistorialResponse> historial(Long usuarioId, Long acuerdoId) {
        buscarParticipando(usuarioId, acuerdoId);
        return historialRepository.findByAcuerdoIdOrderByFechaAscIdAsc(acuerdoId).stream()
                .map(HistorialResponse::de)
                .toList();
    }

    @Transactional
    public AcuerdoResponse cambiarEstado(Long usuarioId, Long acuerdoId, EstadoAcuerdo nuevo) {
        Acuerdo acuerdo = buscarParticipando(usuarioId, acuerdoId);
        validarCambio(acuerdo, usuarioId, nuevo);

        Usuario yo = usuarioService.buscar(usuarioId);
        Publicacion izquierda = acuerdo.getPublicacionIzquierda();
        Publicacion derecha = acuerdo.getPublicacionDerecha();

        switch (nuevo) {
            case ACEPTADO -> {
                izquierda.setEstado(EstadoPublicacion.EMPAREJADA);
                derecha.setEstado(EstadoPublicacion.EMPAREJADA);
                registrarCambio(acuerdo, yo, ACEPTADO);
                cancelarOtrasPropuestas(acuerdo, yo);
            }
            case CANCELADO -> {
                if (acuerdo.getEstado() == ACEPTADO) {
                    izquierda.setEstado(EstadoPublicacion.ACTIVA);
                    derecha.setEstado(EstadoPublicacion.ACTIVA);
                }
                registrarCambio(acuerdo, yo, CANCELADO);
            }
            case FINALIZADO -> {
                acuerdo.confirmarFinal(usuarioId);
                if (acuerdo.finalConfirmadoPorAmbos()) {
                    izquierda.setEstado(EstadoPublicacion.CERRADA);
                    derecha.setEstado(EstadoPublicacion.CERRADA);
                    registrarCambio(acuerdo, yo, FINALIZADO);
                }
            }
            default -> registrarCambio(acuerdo, yo, nuevo);
        }

        return respuesta(acuerdo, usuarioId);
    }

    void validarCambio(Acuerdo acuerdo, Long usuarioId, EstadoAcuerdo nuevo) {
        EstadoAcuerdo actual = acuerdo.getEstado();
        if (!actual.puedePasarA(nuevo)) {
            throw new ReglaNegocioException("Un acuerdo " + actual + " no puede pasar a " + nuevo);
        }

        boolean soyProponente = acuerdo.getPropuestoPor().getId().equals(usuarioId);

        switch (nuevo) {
            case ACEPTADO, RECHAZADO -> {
                if (soyProponente) {
                    throw new PermisoDenegadoException("Solo quien recibe la propuesta puede aceptarla o rechazarla");
                }
            }
            case CANCELADO -> {
                if (actual == PENDIENTE && !soyProponente) {
                    throw new PermisoDenegadoException("Para descartar una propuesta recibida, recházala");
                }
            }
            case FINALIZADO -> {
                if (acuerdo.haConfirmadoFinal(usuarioId)) {
                    throw new ReglaNegocioException("Ya has confirmado; falta que confirme la otra persona");
                }
            }
            default -> {
            }
        }

        if (nuevo == ACEPTADO) {
            Publicacion izquierda = acuerdo.getPublicacionIzquierda();
            Publicacion derecha = acuerdo.getPublicacionDerecha();
            if (izquierda.getEstado() != EstadoPublicacion.ACTIVA || derecha.getEstado() != EstadoPublicacion.ACTIVA) {
                throw new ReglaNegocioException("Una de las publicaciones ya no está disponible");
            }
            if (!sonCompatibles(izquierda, derecha)) {
                throw new ReglaNegocioException("Las publicaciones ya no son compatibles");
            }
        }
    }

    List<EstadoAcuerdo> accionesDisponibles(Acuerdo acuerdo, Long usuarioId) {
        return acuerdo.getEstado().siguientesPermitidos().stream()
                .filter(estado -> {
                    try {
                        validarCambio(acuerdo, usuarioId, estado);
                        return true;
                    } catch (ReglaNegocioException | PermisoDenegadoException e) {
                        return false;
                    }
                })
                .toList();
    }

    @Transactional
    public void cancelarPorBaja(Usuario usuario) {
        List<Acuerdo> enCurso = acuerdoRepository.buscarDeUsuario(usuario.getId()).stream()
                .filter(a -> EN_CURSO.contains(a.getEstado()))
                .toList();

        if (enCurso.stream().anyMatch(a -> a.getEstado() == COMPRADO || a.getEstado() == ENTREGADO)) {
            throw new ReglaNegocioException(
                    "Tienes un acuerdo con el par ya comprado. Termínalo antes de eliminar tu cuenta");
        }

        for (Acuerdo acuerdo : enCurso) {
            if (acuerdo.getEstado() == ACEPTADO) {
                acuerdo.getPublicacionIzquierda().setEstado(EstadoPublicacion.ACTIVA);
                acuerdo.getPublicacionDerecha().setEstado(EstadoPublicacion.ACTIVA);
            }
            registrarCambio(acuerdo, usuario, CANCELADO);
        }
    }

    @Transactional(readOnly = true)
    public Acuerdo buscarParticipando(Long usuarioId, Long acuerdoId) {
        Acuerdo acuerdo = acuerdoRepository.findById(acuerdoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Acuerdo no encontrado"));
        if (!acuerdo.participa(usuarioId)) {
            throw new PermisoDenegadoException("No participas en este acuerdo");
        }
        return acuerdo;
    }

    private boolean sonCompatibles(Publicacion a, Publicacion b) {
        return a.getModelo().getId().equals(b.getModelo().getId())
                && a.getTalla().compareTo(b.getTalla()) == 0
                && a.getPie() == b.getPie().contrario();
    }

    private void registrarCambio(Acuerdo acuerdo, Usuario usuario, EstadoAcuerdo estado) {
        acuerdo.setEstado(estado);
        historialRepository.save(new HistorialEstado(acuerdo, usuario, estado));
    }

    private void cancelarOtrasPropuestas(Acuerdo aceptado, Usuario usuario) {
        List<Long> publicaciones = List.of(
                aceptado.getPublicacionIzquierda().getId(),
                aceptado.getPublicacionDerecha().getId());

        acuerdoRepository.buscarOtrosConPublicaciones(publicaciones, PENDIENTE, aceptado.getId())
                .forEach(otro -> registrarCambio(otro, usuario, CANCELADO));
    }

    private AcuerdoResponse respuesta(Acuerdo acuerdo, Long usuarioId) {
        long sinLeer = mensajeRepository.countByAcuerdoIdAndEmisorIdNotAndLeidoFalse(acuerdo.getId(), usuarioId);
        return AcuerdoResponse.de(acuerdo, usuarioId, accionesDisponibles(acuerdo, usuarioId), sinLeer);
    }
}
