package com.sneakerfriend.api.repository;

import com.sneakerfriend.api.entity.Acuerdo;
import com.sneakerfriend.api.entity.EstadoAcuerdo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AcuerdoRepository extends JpaRepository<Acuerdo, Long> {

    @Query("""
            SELECT COUNT(a) FROM Acuerdo a
            WHERE a.estado = :estado
              AND (a.publicacionIzquierda.usuario.id = :usuarioId
                   OR a.publicacionDerecha.usuario.id = :usuarioId)
            """)
    long contarPorUsuarioYEstado(@Param("usuarioId") Long usuarioId, @Param("estado") EstadoAcuerdo estado);

    @Query("""
            SELECT a FROM Acuerdo a
            JOIN FETCH a.propuestoPor
            JOIN FETCH a.publicacionIzquierda pi
            JOIN FETCH pi.usuario ui
            JOIN FETCH pi.modelo
            JOIN FETCH a.publicacionDerecha pd
            JOIN FETCH pd.usuario ud
            JOIN FETCH pd.modelo
            WHERE ui.id = :usuarioId OR ud.id = :usuarioId
            ORDER BY a.fechaActualizacion DESC
            """)
    List<Acuerdo> buscarDeUsuario(@Param("usuarioId") Long usuarioId);

    boolean existsByPublicacionIzquierdaIdAndPublicacionDerechaIdAndEstadoIn(
            Long publicacionIzquierdaId, Long publicacionDerechaId, Collection<EstadoAcuerdo> estados);

    @Query("""
            SELECT a FROM Acuerdo a
            WHERE a.estado = :estado
              AND (a.publicacionIzquierda.id = :publicacionId OR a.publicacionDerecha.id = :publicacionId)
            """)
    List<Acuerdo> buscarConPublicacion(@Param("publicacionId") Long publicacionId,
                                       @Param("estado") EstadoAcuerdo estado);

    @Query("""
            SELECT a FROM Acuerdo a
            WHERE a.estado = :estado
              AND a.id <> :excluirId
              AND (a.publicacionIzquierda.id IN :publicacionIds OR a.publicacionDerecha.id IN :publicacionIds)
            """)
    List<Acuerdo> buscarOtrosConPublicaciones(@Param("publicacionIds") Collection<Long> publicacionIds,
                                              @Param("estado") EstadoAcuerdo estado,
                                              @Param("excluirId") Long excluirId);
}
