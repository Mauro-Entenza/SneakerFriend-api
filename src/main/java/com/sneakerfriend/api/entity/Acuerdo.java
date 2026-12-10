package com.sneakerfriend.api.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "acuerdo")
public class Acuerdo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publicacion_izquierda_id", nullable = false)
    private Publicacion publicacionIzquierda;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "publicacion_derecha_id", nullable = false)
    private Publicacion publicacionDerecha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "propuesto_por_id", nullable = false)
    private Usuario propuestoPor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoAcuerdo estado = EstadoAcuerdo.PENDIENTE;

    @Column(name = "confirmacion_final_izquierda", nullable = false, columnDefinition = "boolean default false")
    private boolean confirmacionFinalIzquierda = false;

    @Column(name = "confirmacion_final_derecha", nullable = false, columnDefinition = "boolean default false")
    private boolean confirmacionFinalDerecha = false;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion;

    protected Acuerdo() {
    }

    public Acuerdo(Publicacion publicacionIzquierda, Publicacion publicacionDerecha, Usuario propuestoPor) {
        this.publicacionIzquierda = publicacionIzquierda;
        this.publicacionDerecha = publicacionDerecha;
        this.propuestoPor = propuestoPor;
    }

    @PrePersist
    void alCrear() {
        this.fechaCreacion = LocalDateTime.now();
        this.fechaActualizacion = this.fechaCreacion;
    }

    @PreUpdate
    void alActualizar() {
        this.fechaActualizacion = LocalDateTime.now();
    }

    public Usuario getUsuarioIzquierda() {
        return publicacionIzquierda.getUsuario();
    }

    public Usuario getUsuarioDerecha() {
        return publicacionDerecha.getUsuario();
    }

    public boolean participa(Long usuarioId) {
        return getUsuarioIzquierda().getId().equals(usuarioId) || getUsuarioDerecha().getId().equals(usuarioId);
    }

    public Pie pieDe(Long usuarioId) {
        return getUsuarioIzquierda().getId().equals(usuarioId) ? Pie.IZQUIERDO : Pie.DERECHO;
    }

    public Usuario otroParticipante(Long usuarioId) {
        return getUsuarioIzquierda().getId().equals(usuarioId) ? getUsuarioDerecha() : getUsuarioIzquierda();
    }

    public boolean haConfirmadoFinal(Long usuarioId) {
        return pieDe(usuarioId) == Pie.IZQUIERDO ? confirmacionFinalIzquierda : confirmacionFinalDerecha;
    }

    public void confirmarFinal(Long usuarioId) {
        if (pieDe(usuarioId) == Pie.IZQUIERDO) {
            confirmacionFinalIzquierda = true;
        } else {
            confirmacionFinalDerecha = true;
        }
    }

    public boolean finalConfirmadoPorAmbos() {
        return confirmacionFinalIzquierda && confirmacionFinalDerecha;
    }

    public boolean chatAbierto() {
        return !estado.esFinal();
    }

    public Long getId() { return id; }

    public Publicacion getPublicacionIzquierda() { return publicacionIzquierda; }

    public Publicacion getPublicacionDerecha() { return publicacionDerecha; }

    public Usuario getPropuestoPor() { return propuestoPor; }

    public EstadoAcuerdo getEstado() { return estado; }
    public void setEstado(EstadoAcuerdo estado) { this.estado = estado; }

    public boolean isConfirmacionFinalIzquierda() { return confirmacionFinalIzquierda; }

    public boolean isConfirmacionFinalDerecha() { return confirmacionFinalDerecha; }

    public LocalDateTime getFechaCreacion() { return fechaCreacion; }

    public LocalDateTime getFechaActualizacion() { return fechaActualizacion; }
}
