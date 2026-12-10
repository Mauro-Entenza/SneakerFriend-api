package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.AuthResponse;
import com.sneakerfriend.api.dto.LoginRequest;
import com.sneakerfriend.api.dto.RegistroRequest;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ConflictoException;
import com.sneakerfriend.api.repository.UsuarioRepository;
import com.sneakerfriend.api.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRETO = "zycwJSvgP5BbQtD8BcJK6yMRR/LNFpKb2Ois8o3YW0w=";

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;

    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRETO, 3_600_000);
        authService = new AuthService(usuarioRepository, passwordEncoder, jwtService, authenticationManager);
    }

    @Test
    void registrar_guardaUsuarioConEmailNormalizadoYPasswordCifrada() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@mail.com")).thenReturn(false);
        when(passwordEncoder.encode("secreta123")).thenReturn("HASH");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthResponse respuesta = authService.registrar(
                new RegistroRequest("  Ana  ", "  Ana@Mail.com ", "secreta123", true));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertThat(guardado.getNombre()).isEqualTo("Ana");
        assertThat(guardado.getEmail()).isEqualTo("ana@mail.com");
        assertThat(guardado.getPasswordHash()).isEqualTo("HASH");
        assertThat(guardado.isAceptaPrivacidad()).isTrue();

        assertThat(respuesta.tipo()).isEqualTo("Bearer");
        assertThat(jwtService.extraerEmail(respuesta.token())).isEqualTo("ana@mail.com");
        assertThat(respuesta.usuario().perfilCompleto()).isFalse();
    }

    @Test
    void registrar_conEmailExistente_lanzaConflicto() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registrar(
                new RegistroRequest("Ana", "ana@mail.com", "secreta123", true)))
                .isInstanceOf(ConflictoException.class);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void login_correcto_devuelveToken() {
        Usuario ana = new Usuario("Ana", "ana@mail.com", "HASH", true);
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(ana, null, ana.getAuthorities()));

        AuthResponse respuesta = authService.login(new LoginRequest("ANA@mail.com", "secreta123"));

        assertThat(jwtService.extraerEmail(respuesta.token())).isEqualTo("ana@mail.com");
        verify(authenticationManager).authenticate(
                new UsernamePasswordAuthenticationToken("ana@mail.com", "secreta123"));
    }

    @Test
    void login_incorrecto_propagaBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("x"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("ana@mail.com", "mal")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
