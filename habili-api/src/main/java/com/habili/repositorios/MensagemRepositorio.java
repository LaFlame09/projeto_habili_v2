package com.habili.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.habili.entidades.Mensagem;

public interface MensagemRepositorio extends JpaRepository<Mensagem, Long> {

    @EntityGraph(attributePaths = { "autor", "servico", "servico.prestador", "servico.prestador.usuario" })
    List<Mensagem> findTop100ByConversaIdOrderByIdDesc(Long conversaId);

    @EntityGraph(attributePaths = { "autor", "servico", "servico.prestador", "servico.prestador.usuario" })
    List<Mensagem> findByConversaIdAndIdGreaterThanOrderByIdAsc(Long conversaId, Long aposId);

    @EntityGraph(attributePaths = { "autor", "servico" })
    Mensagem findFirstByConversaIdOrderByIdDesc(Long conversaId);

    // mensagens de outra pessoa depois da última que o usuário viu naquela conversa
    @Query("select count(m) from Mensagem m where m.conversa.id = :conversaId and m.autor.id <> :usuarioId and m.id > :lidoAte")
    long naoLidasNaConversa(Long conversaId, Long usuarioId, long lidoAte);

    // total de não lidas do usuário em todas as conversas (bolinha do ícone de chat)
    @Query("""
            select count(m) from Mensagem m join m.conversa c
            where m.autor.id <> :usuarioId
              and ((c.usuarioMenor.id = :usuarioId and m.id > coalesce(c.lidoAteMenor, 0))
                or (c.usuarioMaior.id = :usuarioId and m.id > coalesce(c.lidoAteMaior, 0)))""")
    long totalNaoLidas(Long usuarioId);
}
