package com.sneakerfriend.api.repository;

import com.sneakerfriend.api.entity.EstadoPublicacion;
import com.sneakerfriend.api.entity.Pie;
import com.sneakerfriend.api.entity.Publicacion;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Locale;

public final class PublicacionSpecs {

    private PublicacionSpecs() {
    }

    public static Specification<Publicacion> conEstado(EstadoPublicacion estado) {
        return (root, query, cb) -> cb.equal(root.get("estado"), estado);
    }

    public static Specification<Publicacion> deOtroUsuario(Long usuarioId) {
        return (root, query, cb) -> cb.notEqual(root.get("usuario").get("id"), usuarioId);
    }

    public static Specification<Publicacion> marcaContiene(String marca) {
        return (root, query, cb) -> {
            if (marca == null || marca.isBlank()) {
                return null;
            }
            String patron = "%" + marca.trim().toLowerCase(Locale.ROOT) + "%";
            return cb.like(cb.lower(root.get("modelo").get("marca")), patron);
        };
    }

    public static Specification<Publicacion> deModelo(Long modeloId) {
        return (root, query, cb) -> modeloId == null ? null : cb.equal(root.get("modelo").get("id"), modeloId);
    }

    public static Specification<Publicacion> deTalla(BigDecimal talla) {
        return (root, query, cb) -> talla == null ? null : cb.equal(root.get("talla"), talla);
    }

    public static Specification<Publicacion> dePie(Pie pie) {
        return (root, query, cb) -> pie == null ? null : cb.equal(root.get("pie"), pie);
    }
}
