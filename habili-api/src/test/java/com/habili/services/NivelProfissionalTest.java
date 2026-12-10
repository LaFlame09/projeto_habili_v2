package com.habili.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.habili.services.NivelProfissional.Indicadores;

class NivelProfissionalTest {

    @Test
    void semHistoricoEIniciante() {
        assertEquals("Iniciante", NivelProfissional.calcular(new Indicadores(0, 0, 0, 0)).nome());
    }

    @Test
    void tresConcluidasViraBronze() {
        assertEquals("Bronze", NivelProfissional.calcular(new Indicadores(3, 0, 0, 0)).nome());
    }

    @Test
    void prataExigeNotaAvaliacoesETaxa() {
        assertEquals("Prata", NivelProfissional.calcular(new Indicadores(10, 2, 5, 4.2)).nome());
        // nota baixa mantém Bronze
        assertEquals("Bronze", NivelProfissional.calcular(new Indicadores(10, 0, 5, 3.5)).nome());
        // taxa de conclusão baixa (10 de 20 = 50%) mantém Bronze
        assertEquals("Bronze", NivelProfissional.calcular(new Indicadores(10, 10, 5, 4.9)).nome());
    }

    @Test
    void eliteEoTopoENaoTemProximo() {
        var detalhe = NivelProfissional.detalhar(new Indicadores(100, 0, 50, 4.8));
        assertEquals("Elite", detalhe.atual().nome());
        assertNull(detalhe.proximo());
        assertTrue(detalhe.requisitos().isEmpty());
    }

    @Test
    void detalheMostraRequisitosDoProximoNivel() {
        var detalhe = NivelProfissional.detalhar(new Indicadores(3, 0, 0, 0));
        assertEquals("Prata", detalhe.proximo().nome());
        assertEquals(4, detalhe.requisitos().size());
        assertTrue(detalhe.requisitos().stream().noneMatch(r -> r.cumprido() && r.descricao().startsWith("Nota")));
    }

    @Test
    void detalheTrazEscadaCompletaEIndicadores() {
        var detalhe = NivelProfissional.detalhar(new Indicadores(12, 3, 6, 4.25));
        assertEquals(5, detalhe.escada().size());
        assertEquals("Elite", detalhe.escada().get(4).nome());
        assertEquals(12, detalhe.indicadores().concluidas());
        assertEquals(80, detalhe.indicadores().taxaConclusaoPct());
    }
}
