package com.habili.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.habili.entidades.DisputaMensagem;

public interface DisputaMensagemRepositorio extends JpaRepository<DisputaMensagem, Long> {

    @EntityGraph(attributePaths = { "autor" })
    List<DisputaMensagem> findByDisputaIdOrderByCriadoEmAscIdAsc(Long disputaId);
}
