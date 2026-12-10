package com.habili.repositorios;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.habili.entidades.Disputa;
import com.habili.entidades.enums.StatusDisputa;

public interface DisputaRepositorio extends JpaRepository<Disputa, Long> {

    @EntityGraph(attributePaths = { "contratacao", "contratacao.servico", "contratacao.cliente",
            "contratacao.servico.prestador", "contratacao.servico.prestador.usuario", "abertaPor" })
    Optional<Disputa> findFirstByContratacaoIdOrderByIdDesc(Long contratacaoId);

    boolean existsByContratacaoIdAndStatus(Long contratacaoId, StatusDisputa status);

    @EntityGraph(attributePaths = { "contratacao", "contratacao.servico", "contratacao.cliente",
            "contratacao.servico.prestador", "contratacao.servico.prestador.usuario", "abertaPor" })
    List<Disputa> findByStatusOrderByCriadoEmAscIdAsc(StatusDisputa status);

    @EntityGraph(attributePaths = { "contratacao", "contratacao.servico", "contratacao.cliente",
            "contratacao.servico.prestador", "contratacao.servico.prestador.usuario", "abertaPor" })
    Optional<Disputa> findById(Long id);
}
