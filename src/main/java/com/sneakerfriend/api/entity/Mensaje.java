package com.sneakerfriend.api.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "mensaje")
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "acuerdo_id", nullable = false)
    private Acuerdo acuerdo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emisor_id", nullable = false)
    private Usuario emisor;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String texto;

    @Column(name = "fecha_envio", nullable = false, updatable = false)
    private LocalDateTime fechaEnvio;

    @Column(nullable = false)
    private boolean leido = false;

    protected Mensaje() {
    }

    public Mensaje(Acuerdo acuerdo, Usuario emisor, String texto) {
        this.acuerdo = acuerdo;
        this.emisor = emisor;
        this.texto = texto;
    }

    @PrePersist
    void alCrear() {
        this.fechaEnvio = LocalDateTime.now();
    }

    public Long getId() { return id; }

    public Acuerdo getAcuerdo() { return acuerdo; }

    public Usuario getEmisor() { return emisor; }

    public String getTexto() { return texto; }

    public LocalDateTime getFechaEnvio() { return fechaEnvio; }

    public boolean isLeido() { return leido; }
    public void setLeido(boolean leido) { this.leido = leido; }
}
