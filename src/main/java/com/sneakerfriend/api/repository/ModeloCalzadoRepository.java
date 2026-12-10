package com.sneakerfriend.api.repository;

import com.sneakerfriend.api.entity.ModeloCalzado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ModeloCalzadoRepository extends JpaRepository<ModeloCalzado, Long> {

    List<ModeloCalzado> findAllByOrderByMarcaAscModeloAsc();

    List<ModeloCalzado> findByMarcaContainingIgnoreCaseOrderByMarcaAscModeloAsc(String marca);

    Optional<ModeloCalzado> findByMarcaIgnoreCaseAndModeloIgnoreCase(String marca, String modelo);

    @Query("SELECT DISTINCT m.marca FROM ModeloCalzado m ORDER BY m.marca")
    List<String> listarMarcas();
}
