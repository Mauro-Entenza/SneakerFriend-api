package com.sneakerfriend.api.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "historial_estado")
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "acuerdo_id", nullable = false)
    private Acuerdo acuerdo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoAcuerdo estado;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;

    protected HistorialEstado() {
    }

    public HistorialEstado(Acuerdo acuerdo, Usuario usuario, EstadoAcuerdo estado) {
        this.acuerdo = acuerdo;
        this.usuario = usuario;
        this.estado = estado;
    }

    @PrePersist
    void alCrear() {
        this.fecha = LocalDateTime.now();
    }

    public Long getId() { return id; }

    public Acuerdo getAcuerdo() { return acuerdo; }

    public Usuario getUsuario() { return usuario; }

    public EstadoAcuerdo getEstado() { return estado; }

    public LocalDateTime getFecha() { return fecha; }
}
