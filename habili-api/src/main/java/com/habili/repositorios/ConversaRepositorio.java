package com.habili.repositorios;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.habili.entidades.Conversa;

public interface ConversaRepositorio extends JpaRepository<Conversa, Long> {

    @EntityGraph(attributePaths = { "usuarioMenor", "usuarioMaior" })
    Optional<Conversa> findByUsuarioMenorIdAndUsuarioMaiorId(Long menorId, Long maiorId);

    @EntityGraph(attributePaths = { "usuarioMenor", "usuarioMaior" })
    Optional<Conversa> findById(Long id);

    @EntityGraph(attributePaths = { "usuarioMenor", "usuarioMaior" })
    @Query("""
            select c from Conversa c
            where c.usuarioMenor.id = :usuarioId or c.usuarioMaior.id = :usuarioId
            order by c.ultimaMensagemEm desc, c.id desc""")
    List<Conversa> doUsuario(Long usuarioId);
}
