package com.habili.repositorios;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.habili.entidades.Avaliacao;
import com.habili.entidades.enums.TipoAvaliacao;

public interface AvaliacaoRepositorio extends JpaRepository<Avaliacao, Long> {

    @EntityGraph(attributePaths = { "contratacao", "contratacao.servico", "avaliador", "avaliado" })
    Optional<Avaliacao> findByContratacaoIdAndAvaliadorId(Long contratacaoId, Long avaliadorId);

    boolean existsByContratacaoIdAndTipo(Long contratacaoId, TipoAvaliacao tipo);

    // avaliações de um tipo sobre uma pessoa, da mais recente para a mais antiga
    @EntityGraph(attributePaths = { "contratacao", "contratacao.servico", "avaliador", "avaliado" })
    List<Avaliacao> findByTipoAndAvaliadoIdOrderByCriadoEmDescIdDesc(TipoAvaliacao tipo, Long avaliadoId);

    // todas as avaliações de um tipo (usado na vitrine de profissionais)
    @EntityGraph(attributePaths = { "contratacao", "avaliado" })
    List<Avaliacao> findByTipo(TipoAvaliacao tipo);

    // contratações em que existe avaliação do tipo informado
    @Query("select a.contratacao.id from Avaliacao a where a.tipo = :tipo")
    List<Long> contratacoesComTipo(TipoAvaliacao tipo);

    // contratações que o usuário já avaliou
    @Query("select a.contratacao.id from Avaliacao a where a.avaliador.id = :avaliadorId")
    List<Long> contratacoesAvaliadasPor(Long avaliadorId);
}
