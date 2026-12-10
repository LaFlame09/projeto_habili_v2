package com.habili.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import com.habili.entidades.ContratacaoHistorico;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.repositorios.ContratacaoRepositorio.TotalPorPrestador;

// repositório do histórico (só salva e lista)
public interface ContratacaoHistoricoRepositorio extends Repository<ContratacaoHistorico, Long> {

    ContratacaoHistorico save(ContratacaoHistorico historico);

    @EntityGraph(attributePaths = { "autor" })
    List<ContratacaoHistorico> findByContratacaoIdOrderByCriadoEmAscIdAsc(Long contratacaoId);

    @EntityGraph(attributePaths = { "autor" })
    java.util.Optional<ContratacaoHistorico> findByIdAndContratacaoId(Long id, Long contratacaoId);

    // quantas contratações o cliente cancelou ele mesmo (para o nível de cliente)
    @Query("""
            select count(h)
            from ContratacaoHistorico h join h.contratacao c
            where h.statusNovo = :status and h.autor.id = :usuarioId and c.cliente.id = :usuarioId""")
    long cancelamentosComoCliente(Long usuarioId, StatusContratacao status);

    // quantas contratações cada prestador cancelou ele mesmo (para o nível profissional)
    @Query("""
            select c.servico.prestador.id as prestadorId, count(h) as total
            from ContratacaoHistorico h join h.contratacao c
            where h.statusNovo = :status and h.autor.id = c.servico.prestador.usuario.id
            group by c.servico.prestador.id""")
    List<TotalPorPrestador> totaisPorPrestadorComoAutor(StatusContratacao status);
}
