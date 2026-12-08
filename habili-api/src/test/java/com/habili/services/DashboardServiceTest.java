package com.habili.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.habili.entidades.enums.StatusContratacao;
import com.habili.entidades.enums.StatusServico;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.ServicoRepositorio;
import com.habili.repositorios.UsuarioRepositorio;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {
    @Mock UsuarioRepositorio usuarios;
    @Mock PrestadorPerfilRepositorio prestadores;
    @Mock ServicoRepositorio servicos;
    @Mock ContratacaoRepositorio contratacoes;
    @InjectMocks DashboardService service;

    @Test
    void deveCalcularIndicadoresComContagensDoBanco() {
        when(usuarios.count()).thenReturn(18L);
        when(prestadores.countByAtivoTrue()).thenReturn(6L);
        when(servicos.countByStatus(StatusServico.ATIVO)).thenReturn(12L);
        when(contratacoes.countByStatus(StatusContratacao.PENDENTE)).thenReturn(3L);
        when(contratacoes.countByStatus(StatusContratacao.CONCLUIDA)).thenReturn(9L);

        DashboardService.Indicadores resultado = service.consultar();

        assertEquals(18L, resultado.totalUsuarios());
        assertEquals(6L, resultado.totalPrestadores());
        assertEquals(12L, resultado.servicosAtivos());
        assertEquals(3L, resultado.pedidosPendentes());
        assertEquals(9L, resultado.contratacoesConcluidas());
    }
}
