package com.sneakerfriend.api.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "modelo_calzado",
        uniqueConstraints = @UniqueConstraint(name = "uk_modelo_marca_modelo", columnNames = {"marca", "modelo"}))
public class ModeloCalzado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String marca;

    @Column(nullable = false, length = 100)
    private String modelo;

    protected ModeloCalzado() {
    }

    public ModeloCalzado(String marca, String modelo) {
        this.marca = marca;
        this.modelo = modelo;
    }

    public Long getId() { return id; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }
}
