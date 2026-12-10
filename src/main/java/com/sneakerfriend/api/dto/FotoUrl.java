package com.sneakerfriend.api.dto;

import com.sneakerfriend.api.entity.Usuario;

import java.time.ZoneOffset;

public final class FotoUrl {

    private FotoUrl() {
    }

    public static String de(Usuario u) {
        if (u.getFotoArchivo() == null || u.getFotoActualizada() == null) {
            return null;
        }
        long version = u.getFotoActualizada().toEpochSecond(ZoneOffset.UTC);
        return "api/usuarios/" + u.getId() + "/foto?v=" + version;
    }
}
