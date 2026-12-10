package com.sneakerfriend.api.repository;

import com.sneakerfriend.api.entity.HistorialEstado;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<HistorialEstado> findByAcuerdoIdOrderByFechaAscIdAsc(Long acuerdoId);
}
