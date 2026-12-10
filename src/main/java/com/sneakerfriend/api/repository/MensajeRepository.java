package com.sneakerfriend.api.repository;

import com.sneakerfriend.api.entity.Mensaje;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    @EntityGraph(attributePaths = "emisor")
    List<Mensaje> findByAcuerdoIdOrderByFechaEnvioAsc(Long acuerdoId);

    @EntityGraph(attributePaths = "emisor")
    Optional<Mensaje> findFirstByAcuerdoIdOrderByFechaEnvioDescIdDesc(Long acuerdoId);

    long countByAcuerdoIdAndEmisorIdNotAndLeidoFalse(Long acuerdoId, Long usuarioId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Mensaje m SET m.leido = true
            WHERE m.acuerdo.id = :acuerdoId
              AND m.emisor.id <> :usuarioId
              AND m.leido = false
            """)
    int marcarComoLeidos(@Param("acuerdoId") Long acuerdoId, @Param("usuarioId") Long usuarioId);
}
