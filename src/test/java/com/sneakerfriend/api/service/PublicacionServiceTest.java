package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.PublicacionRequest;
import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.HistorialEstado;
import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.ModeloCalzado;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ConflictoException;
import com.sneakerfriend.api.exception.PermisoDenegadoException;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.AcuerdoRepository;
import com.sneakerfriend.api.repository.HistorialEstadoRepository;
import com.sneakerfriend.api.repository.PublicacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicacionServiceTest {

    @Mock
    private PublicacionRepository publicacionRepository;
    @Mock
    private UsuarioService usuarioService;
    @Mock
    private ModeloService modeloService;
    @Mock
    private AcuerdoRepository acuerdoRepository;
    @Mock
    private HistorialEstadoRepository historialRepository;

    @InjectMocks
    private PublicacionService publicacionService;

    private Usuario ana;
    private Usuario luis;
    private ModeloCalzado airForce;

    @BeforeEach
    void setUp() {
        ana = usuario(1L, "Ana");
        luis = usuario(2L, "Luis");
        airForce = new ModeloCalzado("Nike", "Air Force 1");
        ReflectionTestUtils.setField(airForce, "id", 10L);
    }

    @Test
    void crear_normalizaLaTallaYGuarda() {
        when(usuarioService.buscar(1L)).thenReturn(ana);
        when(modeloService.buscar(10L)).thenReturn(airForce);
        when(publicacionRepository.save(any(Publicacion.class))).thenAnswer(inv -> inv.getArgument(0));

        var respuesta = publicacionService.crear(1L,
                new PublicacionRequest(10L, new BigDecimal("42"), Pie.IZQUIERDO, "  Casi nuevas  "));

        assertThat(respuesta.talla()).isEqualByComparingTo("42.0");
        assertThat(respuesta.talla().scale()).isEqualTo(1);
        assertThat(respuesta.descripcion()).isEqualTo("Casi nuevas");
        assertThat(respuesta.estado()).isEqualTo(EstadoPublicacion.ACTIVA);
        assertThat(respuesta.propia()).isTrue();
    }

    @Test
    void crear_duplicada_lanzaConflicto() {
        when(usuarioService.buscar(1L)).thenReturn(ana);
        when(modeloService.buscar(10L)).thenReturn(airForce);
        when(publicacionRepository.existsByUsuarioIdAndModeloIdAndTallaAndPieAndEstado(
                eq(1L), eq(10L), any(), eq(Pie.IZQUIERDO), eq(EstadoPublicacion.ACTIVA))).thenReturn(true);

        assertThatThrownBy(() -> publicacionService.crear(1L,
                new PublicacionRequest(10L, new BigDecimal("42.5"), Pie.IZQUIERDO, null)))
                .isInstanceOf(ConflictoException.class);

        verify(publicacionRepository, never()).save(any());
    }

    @Test
    void coincidencias_buscaElPieContrarioExcluyendomeAMi() {
        Publicacion mia = publicacion(100L, ana, Pie.IZQUIERDO, "42.5");
        Publicacion suya = publicacion(200L, luis, Pie.DERECHO, "42.5");
        when(publicacionRepository.findById(100L)).thenReturn(Optional.of(mia));
        when(publicacionRepository.buscarCoincidencias(10L, new BigDecimal("42.5"), Pie.DERECHO, 1L,
                EstadoPublicacion.ACTIVA)).thenReturn(List.of(suya));

        var resultado = publicacionService.buscarCoincidencias(1L, 100L);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).id()).isEqualTo(200L);
        assertThat(resultado.get(0).propia()).isFalse();
    }

    @Test
    void coincidencias_dePublicacionAjena_lanzaPermisoDenegado() {
        Publicacion suya = publicacion(200L, luis, Pie.DERECHO, "42.5");
        when(publicacionRepository.findById(200L)).thenReturn(Optional.of(suya));

        assertThatThrownBy(() -> publicacionService.buscarCoincidencias(1L, 200L))
                .isInstanceOf(PermisoDenegadoException.class);
    }

    @Test
    void coincidencias_dePublicacionNoActiva_devuelveListaVacia() {
        Publicacion mia = publicacion(100L, ana, Pie.IZQUIERDO, "42.5");
        mia.setEstado(EstadoPublicacion.CERRADA);
        when(publicacionRepository.findById(100L)).thenReturn(Optional.of(mia));

        assertThat(publicacionService.buscarCoincidencias(1L, 100L)).isEmpty();
        verify(publicacionRepository, never()).buscarCoincidencias(any(), any(), any(), any(), any());
    }

    @Test
    void cerrar_conAcuerdoEnCurso_lanzaReglaNegocio() {
        Publicacion mia = publicacion(100L, ana, Pie.IZQUIERDO, "42.5");
        mia.setEstado(EstadoPublicacion.EMPAREJADA);
        when(publicacionRepository.findById(100L)).thenReturn(Optional.of(mia));

        assertThatThrownBy(() -> publicacionService.cerrar(1L, 100L))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void cerrar_cambiaElEstadoACerrada() {
        Publicacion mia = publicacion(100L, ana, Pie.IZQUIERDO, "42.5");
        when(publicacionRepository.findById(100L)).thenReturn(Optional.of(mia));

        publicacionService.cerrar(1L, 100L);

        assertThat(mia.getEstado()).isEqualTo(EstadoPublicacion.CERRADA);
    }

    @Test
    void cerrar_cancelaLasPropuestasPendientes() {
        Publicacion mia = publicacion(100L, ana, Pie.IZQUIERDO, "42.5");
        Publicacion suya = publicacion(200L, luis, Pie.DERECHO, "42.5");
        Acuerdo pendiente = new Acuerdo(mia, suya, luis);
        when(publicacionRepository.findById(100L)).thenReturn(Optional.of(mia));
        when(acuerdoRepository.buscarConPublicacion(100L, EstadoAcuerdo.PENDIENTE)).thenReturn(List.of(pendiente));

        publicacionService.cerrar(1L, 100L);

        assertThat(pendiente.getEstado()).isEqualTo(EstadoAcuerdo.CANCELADO);
        verify(historialRepository).save(any(HistorialEstado.class));
    }

    private Usuario usuario(Long id, String nombre) {
        Usuario u = new Usuario(nombre, nombre.toLowerCase() + "@mail.com", "HASH", true);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    private Publicacion publicacion(Long id, Usuario autor, Pie pie, String talla) {
        Publicacion p = new Publicacion(autor, airForce, new BigDecimal(talla), pie, null);
        ReflectionTestUtils.setField(p, "id", id);
        return p;
    }
}
