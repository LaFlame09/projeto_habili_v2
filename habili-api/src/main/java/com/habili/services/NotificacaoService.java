package com.habili.services;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Contratacao;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.recursos.NotificacaoRecurso.ResumoNotificacoes;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.MensagemRepositorio;
import com.habili.repositorios.UsuarioRepositorio;

/**
 * Avisos para o prestador. Um pedido é "novo" quando está PENDENTE e foi criado depois da última vez que o
 * prestador abriu "Pedidos recebidos". Não depende de nenhuma alteração no fluxo de contratação.
 */
@Service
public class NotificacaoService {

    private final ContratacaoRepositorio contratacoes;
    private final UsuarioRepositorio usuarios;
    private final MensagemRepositorio mensagens;

    public NotificacaoService(ContratacaoRepositorio contratacoes, UsuarioRepositorio usuarios,
            MensagemRepositorio mensagens) {
        this.contratacoes = contratacoes;
        this.usuarios = usuarios;
        this.mensagens = mensagens;
    }

    @Transactional(readOnly = true)
    public ResumoNotificacoes resumo(Usuario logado) {
        Usuario usuario = buscar(logado);
        LocalDateTime desde = usuario.getPedidosVistosEm();
        List<Contratacao> pendentes = contratacoes.filtrar(usuario.getId(), false, true, null).stream()
                .filter(c -> c.getStatus() == StatusContratacao.PENDENTE).toList();
        List<Long> novos = pendentes.stream()
                .filter(c -> desde == null || c.getCriadoEm().isAfter(desde)).map(Contratacao::getId).toList();
        return new ResumoNotificacoes(novos.size(), novos, pendentes.size(), mensagens.totalNaoLidas(usuario.getId()));
    }

    // marca os pedidos de agora como vistos (some a bolinha do menu)
    @Transactional
    public void marcarPedidosVistos(Usuario logado) {
        Usuario usuario = buscar(logado);
        usuario.setPedidosVistosEm(LocalDateTime.now());
        usuarios.save(usuario);
    }

    private Usuario buscar(Usuario logado) {
        if (logado == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "entre na conta");
        }
        return usuarios.findById(logado.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "usuário não encontrado"));
    }
}
