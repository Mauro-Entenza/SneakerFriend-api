package com.sneakerfriend.api.service;

import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.HistorialEstado;
import com.sneakerfriend.api.entity.ModeloCalzado;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.PermisoDenegadoException;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.AcuerdoRepository;
import com.sneakerfriend.api.repository.HistorialEstadoRepository;
import com.sneakerfriend.api.repository.MensajeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static com.sneakerfriend.api.entity.EstadoAcuerdo.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcuerdoServiceTest {

    @Mock
    private AcuerdoRepository acuerdoRepository;
    @Mock
    private HistorialEstadoRepository historialRepository;
    @Mock
    private MensajeRepository mensajeRepository;
    @Mock
    private PublicacionService publicacionService;
    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private AcuerdoService acuerdoService;

    private static final long ANA = 1L;
    private static final long BETO = 2L;

    private Acuerdo acuerdo;
    private Usuario ana;

    @BeforeEach
    void setUp() {
        ana = usuario(ANA, "Ana");
        Usuario beto = usuario(BETO, "Beto");
        ModeloCalzado modelo = new ModeloCalzado("Nike", "Air Force 1");
        ReflectionTestUtils.setField(modelo, "id", 10L);

        Publicacion izquierda = new Publicacion(ana, modelo, new BigDecimal("42.5"), Pie.IZQUIERDO, null);
        Publicacion derecha = new Publicacion(beto, modelo, new BigDecimal("42.5"), Pie.DERECHO, null);
        acuerdo = new Acuerdo(izquierda, derecha, beto);
    }

    @Test
    void pendiente_quienProponeSoloPuedeCancelar() {
        assertThat(acuerdoService.accionesDisponibles(acuerdo, BETO)).containsExactly(CANCELADO);
    }

    @Test
    void pendiente_quienRecibePuedeAceptarORechazar() {
        assertThat(acuerdoService.accionesDisponibles(acuerdo, ANA)).containsExactly(ACEPTADO, RECHAZADO);
    }

    @Test
    void aceptarLaPropiaPropuesta_esPermisoDenegado() {
        assertThatThrownBy(() -> acuerdoService.validarCambio(acuerdo, BETO, ACEPTADO))
                .isInstanceOf(PermisoDenegadoException.class);
    }

    @Test
    void saltarseEstados_esReglaDeNegocio() {
        assertThatThrownBy(() -> acuerdoService.validarCambio(acuerdo, ANA, FINALIZADO))
                .isInstanceOf(ReglaNegocioException.class);
    }

    @Test
    void entregado_cadaUnoConfirmaUnaVez() {
        acuerdo.setEstado(EstadoAcuerdo.ENTREGADO);
        assertThat(acuerdoService.accionesDisponibles(acuerdo, ANA)).containsExactly(FINALIZADO);

        acuerdo.confirmarFinal(ANA);

        assertThat(acuerdoService.accionesDisponibles(acuerdo, ANA)).isEmpty();
        assertThat(acuerdoService.accionesDisponibles(acuerdo, BETO)).containsExactly(FINALIZADO);
        assertThat(acuerdo.finalConfirmadoPorAmbos()).isFalse();

        acuerdo.confirmarFinal(BETO);
        assertThat(acuerdo.finalConfirmadoPorAmbos()).isTrue();
    }

    @Test
    void participantesYPies() {
        assertThat(acuerdo.participa(ANA)).isTrue();
        assertThat(acuerdo.participa(99L)).isFalse();
        assertThat(acuerdo.pieDe(ANA)).isEqualTo(Pie.IZQUIERDO);
        assertThat(acuerdo.otroParticipante(ANA).getId()).isEqualTo(BETO);
    }

    @Test
    void baja_conElParYaComprado_noSePermiteYNoCambiaNada() {
        acuerdo.setEstado(COMPRADO);
        when(acuerdoRepository.buscarDeUsuario(ANA)).thenReturn(List.of(acuerdo));

        assertThatThrownBy(() -> acuerdoService.cancelarPorBaja(ana))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("comprado");

        assertThat(acuerdo.getEstado()).isEqualTo(COMPRADO);
        verify(historialRepository, never()).save(any());
    }

    @Test
    void baja_cancelaElAcuerdoAceptadoYReactivaLasPublicaciones() {
        acuerdo.setEstado(ACEPTADO);
        acuerdo.getPublicacionIzquierda().setEstado(EstadoPublicacion.EMPAREJADA);
        acuerdo.getPublicacionDerecha().setEstado(EstadoPublicacion.EMPAREJADA);
        when(acuerdoRepository.buscarDeUsuario(ANA)).thenReturn(List.of(acuerdo));

        acuerdoService.cancelarPorBaja(ana);

        assertThat(acuerdo.getEstado()).isEqualTo(CANCELADO);
        assertThat(acuerdo.getPublicacionDerecha().getEstado()).isEqualTo(EstadoPublicacion.ACTIVA);
        verify(historialRepository).save(any(HistorialEstado.class));
    }

    @Test
    void baja_cancelaLasPendientesYNoTocaLosTerminados() {
        Acuerdo finalizado = new Acuerdo(acuerdo.getPublicacionIzquierda(), acuerdo.getPublicacionDerecha(), ana);
        finalizado.setEstado(FINALIZADO);
        when(acuerdoRepository.buscarDeUsuario(ANA)).thenReturn(List.of(acuerdo, finalizado));

        acuerdoService.cancelarPorBaja(ana);

        assertThat(acuerdo.getEstado()).isEqualTo(CANCELADO);
        assertThat(finalizado.getEstado()).isEqualTo(FINALIZADO);
        verify(historialRepository, times(1)).save(any(HistorialEstado.class));
    }

    private Usuario usuario(Long id, String nombre) {
        Usuario u = new Usuario(nombre, nombre.toLowerCase() + "@mail.com", "HASH", true);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }
}
