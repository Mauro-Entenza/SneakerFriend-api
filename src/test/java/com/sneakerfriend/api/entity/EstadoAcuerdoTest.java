package com.sneakerfriend.api.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoAcuerdoTest {

    @Test
    void transicionesPermitidas() {
        assertThat(EstadoAcuerdo.PENDIENTE.puedePasarA(EstadoAcuerdo.ACEPTADO)).isTrue();
        assertThat(EstadoAcuerdo.ACEPTADO.puedePasarA(EstadoAcuerdo.COMPRADO)).isTrue();
        assertThat(EstadoAcuerdo.COMPRADO.puedePasarA(EstadoAcuerdo.ENTREGADO)).isTrue();
        assertThat(EstadoAcuerdo.ENTREGADO.puedePasarA(EstadoAcuerdo.FINALIZADO)).isTrue();
    }

    @Test
    void transicionesNoPermitidas() {
        assertThat(EstadoAcuerdo.PENDIENTE.puedePasarA(EstadoAcuerdo.FINALIZADO)).isFalse();
        assertThat(EstadoAcuerdo.COMPRADO.puedePasarA(EstadoAcuerdo.CANCELADO)).isFalse();
        assertThat(EstadoAcuerdo.FINALIZADO.siguientesPermitidos()).isEmpty();
    }

    @Test
    void pieContrario() {
        assertThat(Pie.IZQUIERDO.contrario()).isEqualTo(Pie.DERECHO);
        assertThat(Pie.DERECHO.contrario()).isEqualTo(Pie.IZQUIERDO);
    }
}
