package com.sneakerfriend.api.service;

import com.sneakerfriend.api.dto.AuthResponse;
import com.sneakerfriend.api.dto.LoginRequest;
import com.sneakerfriend.api.dto.RegistroRequest;
import com.sneakerfriend.api.dto.UsuarioResponse;
import com.sneakerfriend.api.entity.Usuario;
import com.sneakerfriend.api.exception.ConflictoException;
import com.sneakerfriend.api.repository.UsuarioRepository;
import com.sneakerfriend.api.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuthenticationManager authenticationManager) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        String email = normalizarEmail(req.email());

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictoException("Ya existe una cuenta con ese email");
        }

        Usuario usuario = new Usuario(
                req.nombre().trim(),
                email,
                passwordEncoder.encode(req.password()),
                req.aceptaPrivacidad());

        Usuario guardado = usuarioRepository.save(usuario);
        return respuestaCon(guardado);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizarEmail(req.email()), req.password()));

        Usuario usuario = (Usuario) auth.getPrincipal();
        return respuestaCon(usuario);
    }

    private AuthResponse respuestaCon(Usuario usuario) {
        String token = jwtService.generarToken(usuario.getEmail());
        return AuthResponse.bearer(token, jwtService.getExpiracionMs(), UsuarioResponse.de(usuario));
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
