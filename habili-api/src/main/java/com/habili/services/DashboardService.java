package com.habili.services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.habili.entidades.enums.StatusContratacao;
import com.habili.entidades.enums.StatusServico;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.ServicoRepositorio;
import com.habili.repositorios.UsuarioRepositorio;

@Service
public class DashboardService {
    public record Indicadores(long totalUsuarios, long totalPrestadores, long servicosAtivos,
            long pedidosPendentes, long contratacoesConcluidas) {}

    private final UsuarioRepositorio usuarios;
    private final PrestadorPerfilRepositorio prestadores;
    private final ServicoRepositorio servicos;
    private final ContratacaoRepositorio contratacoes;

    public DashboardService(UsuarioRepositorio usuarios, PrestadorPerfilRepositorio prestadores,
            ServicoRepositorio servicos, ContratacaoRepositorio contratacoes) {
        this.usuarios = usuarios;
        this.prestadores = prestadores;
        this.servicos = servicos;
        this.contratacoes = contratacoes;
    }

    @Transactional(readOnly = true)
    public Indicadores consultar() {
        return new Indicadores(usuarios.count(), prestadores.countByAtivoTrue(),
                servicos.countByStatus(StatusServico.ATIVO),
                contratacoes.countByStatus(StatusContratacao.PENDENTE),
                contratacoes.countByStatus(StatusContratacao.CONCLUIDA));
    }
}
