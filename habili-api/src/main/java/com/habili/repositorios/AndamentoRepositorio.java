package com.habili.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.habili.entidades.Andamento;

public interface AndamentoRepositorio extends JpaRepository<Andamento, Long> {

    List<Andamento> findByContratacaoIdOrderByCriadoEmAscIdAsc(Long contratacaoId);

    Andamento findFirstByContratacaoIdOrderByCriadoEmDescIdDesc(Long contratacaoId);
}
