package com.sneakerfriend.api.repository;

import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PublicacionRepository extends JpaRepository<Publicacion, Long>, JpaSpecificationExecutor<Publicacion> {

    @EntityGraph(attributePaths = {"modelo", "usuario"})
    List<Publicacion> findByUsuarioIdOrderByFechaCreacionDesc(Long usuarioId);

    @Override
    @EntityGraph(attributePaths = {"modelo", "usuario"})
    List<Publicacion> findAll(Specification<Publicacion> spec, Sort sort);

    boolean existsByUsuarioIdAndModeloIdAndTallaAndPieAndEstado(
            Long usuarioId, Long modeloId, BigDecimal talla, Pie pie, EstadoPublicacion estado);

    @Query("""
            SELECT p FROM Publicacion p
            JOIN FETCH p.modelo
            JOIN FETCH p.usuario u
            WHERE p.modelo.id = :modeloId
              AND p.talla = :talla
              AND p.pie = :pie
              AND u.id <> :usuarioId
              AND p.estado = :estado
            ORDER BY p.fechaCreacion DESC
            """)
    List<Publicacion> buscarCoincidencias(@Param("modeloId") Long modeloId,
                                          @Param("talla") BigDecimal talla,
                                          @Param("pie") Pie pie,
                                          @Param("usuarioId") Long usuarioId,
                                          @Param("estado") EstadoPublicacion estado);
}
