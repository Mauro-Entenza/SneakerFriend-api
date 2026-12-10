package com.sneakerfriend.api.service;

import com.sneakerfriend.api.entity.ModeloCalzado;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ReglaNegocioException;
import com.sneakerfriend.api.repository.PublicacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    @Mock
    private UsuarioService usuarioService;
    @Mock
    private AcuerdoService acuerdoService;
    @Mock
    private PublicacionService publicacionService;
    @Mock
    private PublicacionRepository publicacionRepository;
    @Mock
    private FotoService fotoService;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private CuentaService cuentaService;

    private Usuario ana;

    @BeforeEach
    void setUp() {
        ana = new Usuario("Ana", "ana@mail.com", "HASH", true);
        ReflectionTestUtils.setField(ana, "id", 1L);
        ana.setPie(Pie.IZQUIERDO);
        ana.setTallaHabitual(new BigDecimal("42.5"));
        ana.setCiudad("Zaragoza");
        when(usuarioService.buscar(1L)).thenReturn(ana);
    }

    @Test
    void contrasenaIncorrecta_noHaceNada() {
        when(passwordEncoder.matches("mala", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> cuentaService.eliminar(1L, "mala"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("contraseña");

        verifyNoInteractions(acuerdoService, publicacionRepository, publicacionService, fotoService);
        assertThat(ana.isEliminado()).isFalse();
        assertThat(ana.getNombre()).isEqualTo("Ana");
    }

    @Test
    void bajaCorrecta_cancelaAcuerdosCierraPublicacionesYAnonimiza() {
        ModeloCalzado modelo = new ModeloCalzado("Nike", "Air Force 1");
        Publicacion p1 = new Publicacion(ana, modelo, new BigDecimal("42.5"), Pie.IZQUIERDO, null);
        Publicacion p2 = new Publicacion(ana, modelo, new BigDecimal("40.0"), Pie.IZQUIERDO, null);
        when(passwordEncoder.matches("secreta123", "HASH")).thenReturn(true);
        when(publicacionRepository.findByUsuarioIdOrderByFechaCreacionDesc(1L)).thenReturn(List.of(p1, p2));
        when(passwordEncoder.encode(anyString())).thenReturn("HASH-ALEATORIO");

        cuentaService.eliminar(1L, "secreta123");

        verify(acuerdoService).cancelarPorBaja(ana);
        verify(publicacionService).cerrarYCancelarPropuestas(p1);
        verify(publicacionService).cerrarYCancelarPropuestas(p2);
        verify(fotoService, never()).borrar(anyLong());

        assertThat(ana.isEliminado()).isTrue();
        assertThat(ana.isEnabled()).isFalse();
        assertThat(ana.getNombre()).isEqualTo("Usuario eliminado");
        assertThat(ana.getEmail()).isEqualTo("eliminado-1@sneakerfriend.invalid");
        assertThat(ana.getPassword()).isEqualTo("HASH-ALEATORIO");
        assertThat(ana.getPie()).isNull();
        assertThat(ana.getTallaHabitual()).isNull();
        assertThat(ana.getCiudad()).isNull();
    }

    @Test
    void bajaConFoto_borraLaFoto() {
        ana.cambiarFoto("1-abc.jpg");
        when(passwordEncoder.matches("secreta123", "HASH")).thenReturn(true);
        when(publicacionRepository.findByUsuarioIdOrderByFechaCreacionDesc(1L)).thenReturn(List.of());
        when(passwordEncoder.encode(anyString())).thenReturn("HASH-ALEATORIO");

        cuentaService.eliminar(1L, "secreta123");

        verify(fotoService).borrar(1L);
        assertThat(ana.getFotoArchivo()).isNull();
    }

    @Test
    void conElParYaComprado_seDetieneAntesDeCerrarYAnonimizar() {
        when(passwordEncoder.matches("secreta123", "HASH")).thenReturn(true);
        doThrow(new ReglaNegocioException("Tienes un acuerdo con el par ya comprado"))
                .when(acuerdoService).cancelarPorBaja(ana);

        assertThatThrownBy(() -> cuentaService.eliminar(1L, "secreta123"))
                .isInstanceOf(ReglaNegocioException.class);

        verifyNoInteractions(publicacionRepository, publicacionService, fotoService);
        assertThat(ana.isEliminado()).isFalse();
    }
}
