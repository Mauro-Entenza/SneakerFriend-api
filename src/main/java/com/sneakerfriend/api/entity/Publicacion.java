package com.sneakerfriend.api.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "publicacion")
public class Publicacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modelo_id", nullable = false)
    private ModeloCalzado modelo;

    @Column(nullable = false, precision = 3, scale = 1)
    private BigDecimal talla;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Pie pie;

    @Column(length = 500)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoPublicacion estado = EstadoPublicacion.ACTIVA;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    protected Publicacion() {
    }

    public Publicacion(Usuario usuario, ModeloCalzado modelo, BigDecimal talla, Pie pie, String descripcion) {
        this.usuario = usuario;
        this.modelo = modelo;
        this.talla = talla;
        this.pie = pie;
        this.descripcion = descripcion;
    }

    @PrePersist
    void alCrear() {
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }

    public Usuario getUsuario() { return usuario; }

    public ModeloCalzado getModelo() { return modelo; }
    public void setModelo(ModeloCalzado modelo) { this.modelo = modelo; }

    public BigDecimal getTalla() { return talla; }
    public void setTalla(BigDecimal talla) { this.talla = talla; }

    public Pie getPie() { return pie; }
    public void setPie(Pie pie) { this.pie = pie; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public EstadoPublicacion getEstado() { return estado; }
    public void setEstado(EstadoPublicacion estado) { this.estado = estado; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}
