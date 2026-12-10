package com.sneakerfriend.api.entity;

import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuario")
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Pie pie;

    @Column(name = "talla_habitual", precision = 3, scale = 1)
    private BigDecimal tallaHabitual;

    @Column(length = 100)
    private String ciudad;

    @Column(name = "fecha_registro", nullable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "acepta_privacidad", nullable = false)
    private boolean aceptaPrivacidad;

    @Column(name = "foto_archivo", length = 120)
    private String fotoArchivo;

    @Column(name = "foto_actualizada")
    private LocalDateTime fotoActualizada;

    @Column(name = "fecha_baja")
    private LocalDateTime fechaBaja;

    protected Usuario() {
    }

    public Usuario(String nombre, String email, String passwordHash, boolean aceptaPrivacidad) {
        this.nombre = nombre;
        this.email = email;
        this.passwordHash = passwordHash;
        this.aceptaPrivacidad = aceptaPrivacidad;
    }

    @PrePersist
    void alCrear() {
        this.fechaRegistro = LocalDateTime.now();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return fechaBaja == null; }

    public Long getId() { return id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Pie getPie() { return pie; }
    public void setPie(Pie pie) { this.pie = pie; }

    public BigDecimal getTallaHabitual() { return tallaHabitual; }
    public void setTallaHabitual(BigDecimal tallaHabitual) { this.tallaHabitual = tallaHabitual; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public LocalDateTime getFechaRegistro() { return fechaRegistro; }

    public boolean isAceptaPrivacidad() { return aceptaPrivacidad; }
    public void setAceptaPrivacidad(boolean aceptaPrivacidad) { this.aceptaPrivacidad = aceptaPrivacidad; }

    public String getFotoArchivo() { return fotoArchivo; }

    public LocalDateTime getFotoActualizada() { return fotoActualizada; }

    public void cambiarFoto(String archivo) {
        this.fotoArchivo = archivo;
        this.fotoActualizada = archivo == null ? null : LocalDateTime.now();
    }

    public LocalDateTime getFechaBaja() { return fechaBaja; }

    public boolean isEliminado() { return fechaBaja != null; }

    public void anonimizar(String hashInservible) {
        this.nombre = "Usuario eliminado";
        this.email = "eliminado-" + id + "@sneakerfriend.invalid";
        this.passwordHash = hashInservible;
        this.pie = null;
        this.tallaHabitual = null;
        this.ciudad = null;
        this.fotoArchivo = null;
        this.fotoActualizada = null;
        this.fechaBaja = LocalDateTime.now();
    }
}
