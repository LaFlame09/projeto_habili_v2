package com.habili.services;

import static com.habili.entidades.enums.EtapaAndamento.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class AndamentoServiceTest {

    @Test
    void comecaEmCaminhoOuIniciado() {
        assertEquals(List.of(A_CAMINHO, INICIADO), AndamentoService.proximas(null));
    }

    @Test
    void fluxoNormalAteFinalizar() {
        assertEquals(List.of(INICIADO), AndamentoService.proximas(A_CAMINHO));
        assertTrue(AndamentoService.proximas(INICIADO).contains(FINALIZADO));
        assertEquals(List.of(RETOMADO), AndamentoService.proximas(PAUSADO));
        assertTrue(AndamentoService.proximas(RETOMADO).contains(FINALIZADO));
    }

    @Test
    void finalizadoEhTerminal() {
        assertTrue(AndamentoService.proximas(FINALIZADO).isEmpty());
    }
}
