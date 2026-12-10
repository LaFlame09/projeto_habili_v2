package com.habili.services;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Conversa;
import com.habili.entidades.Mensagem;
import com.habili.entidades.Servico;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.StatusUsuario;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.AvaliacaoRecurso.AvaliacaoResposta;
import com.habili.recursos.ChatRecurso.ConversaResumo;
import com.habili.recursos.ChatRecurso.EnviarRequisicao;
import com.habili.recursos.ChatRecurso.MensagemResposta;
import com.habili.recursos.ChatRecurso.PessoaChat;
import com.habili.recursos.ChatRecurso.ServicoMarcado;
import com.habili.repositorios.ConversaRepositorio;
import com.habili.repositorios.MensagemRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.ServicoRepositorio;
import com.habili.repositorios.UsuarioRepositorio;

/**
 * Chat entre duas pessoas quaisquer. Uma conversa por par de pessoas. As mensagens são buscadas por consulta
 * periódica (o front consulta a cada poucos segundos com "apos=último id"), sem WebSocket.
 */
@Service
public class ChatService {

    private final ConversaRepositorio conversas;
    private final MensagemRepositorio mensagens;
    private final UsuarioRepositorio usuarios;
    private final ServicoRepositorio servicos;
    private final PrestadorPerfilRepositorio prestadores;

    public ChatService(ConversaRepositorio conversas, MensagemRepositorio mensagens, UsuarioRepositorio usuarios,
            ServicoRepositorio servicos, PrestadorPerfilRepositorio prestadores) {
        this.conversas = conversas;
        this.mensagens = mensagens;
        this.usuarios = usuarios;
        this.servicos = servicos;
        this.prestadores = prestadores;
    }

    @Transactional(readOnly = true)
    public List<ConversaResumo> conversas(Usuario logado) {
        exigirLogado(logado);
        return conversas.doUsuario(logado.getId()).stream().map(c -> resumir(c, logado.getId())).toList();
    }

    @Transactional
    public ConversaResumo abrir(Usuario logado, Long outroId) {
        exigirLogado(logado);
        if (logado.getId().equals(outroId)) {
            throw new RegraNegocioException("você não pode conversar consigo mesmo");
        }
        Usuario outro = usuarios.findById(outroId).filter(u -> u.getStatus() == StatusUsuario.ATIVO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "pessoa não encontrada"));
        Long menor = Math.min(logado.getId(), outroId);
        Long maior = Math.max(logado.getId(), outroId);
        Conversa conversa = conversas.findByUsuarioMenorIdAndUsuarioMaiorId(menor, maior).orElseGet(() -> {
            Conversa nova = new Conversa();
            nova.setUsuarioMenor(menor.equals(logado.getId()) ? logado : outro);
            nova.setUsuarioMaior(maior.equals(logado.getId()) ? logado : outro);
            nova.setUltimaMensagemEm(LocalDateTime.now());
            return conversas.save(nova);
        });
        return resumir(conversa, logado.getId());
    }

    @Transactional(readOnly = true)
    public List<MensagemResposta> mensagens(Usuario logado, Long conversaId, Long apos) {
        buscarConversa(logado, conversaId);
        if (apos == null) {
            List<Mensagem> ultimas = new java.util.ArrayList<>(mensagens.findTop100ByConversaIdOrderByIdDesc(conversaId));
            Collections.reverse(ultimas);
            return ultimas.stream().map(ChatService::mensagem).toList();
        }
        return mensagens.findByConversaIdAndIdGreaterThanOrderByIdAsc(conversaId, apos).stream()
                .map(ChatService::mensagem).toList();
    }

    @Transactional
    public MensagemResposta enviar(Usuario logado, Long conversaId, EnviarRequisicao requisicao) {
        Conversa conversa = buscarConversa(logado, conversaId);
        String texto = requisicao.texto().trim();
        if (texto.isEmpty()) {
            throw new RegraNegocioException("escreva a mensagem");
        }
        Servico servico = null;
        if (requisicao.servicoId() != null) {
            servico = servicos.findById(requisicao.servicoId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "serviço não encontrado"));
        }
        Mensagem nova = mensagens.save(new Mensagem(conversa, logado, texto, servico));
        conversa.setUltimaMensagemEm(LocalDateTime.now());
        conversa.marcarLidoAte(logado.getId(), nova.getId()); // a própria mensagem já está "lida" por quem enviou
        conversas.save(conversa);
        return mensagem(nova);
    }

    @Transactional
    public void marcarLida(Usuario logado, Long conversaId) {
        Conversa conversa = buscarConversa(logado, conversaId);
        Mensagem ultima = mensagens.findFirstByConversaIdOrderByIdDesc(conversaId);
        if (ultima != null && ultima.getId() > conversa.lidoAte(logado.getId())) {
            conversa.marcarLidoAte(logado.getId(), ultima.getId());
            conversas.save(conversa);
        }
    }

    @Transactional(readOnly = true)
    public List<PessoaChat> pessoas(Usuario logado, String q) {
        exigirLogado(logado);
        String termo = q == null ? "" : q.trim();
        if (termo.length() < 2) {
            return List.of();
        }
        return usuarios.findTop10ByStatusAndNomeContainingIgnoreCaseAndIdNotOrderByNomeAsc(StatusUsuario.ATIVO, termo,
                logado.getId()).stream().map(this::pessoa).toList();
    }

    @Transactional(readOnly = true)
    public long totalNaoLidas(Long usuarioId) {
        return mensagens.totalNaoLidas(usuarioId);
    }

    // ------------------------------------------------------------------ internos

    private ConversaResumo resumir(Conversa c, Long usuarioId) {
        Mensagem ultima = mensagens.findFirstByConversaIdOrderByIdDesc(c.getId());
        long naoLidas = mensagens.naoLidasNaConversa(c.getId(), usuarioId, c.lidoAte(usuarioId));
        return new ConversaResumo(c.getId(), pessoa(c.outro(usuarioId)), ultima == null ? null : mensagem(ultima),
                naoLidas, c.getUltimaMensagemEm());
    }

    private PessoaChat pessoa(Usuario u) {
        return new PessoaChat(u.getId(), AvaliacaoResposta.abreviar(u.getNome()), u.getFotoUrl(), u.getCidade(),
                u.getUf(), prestadores.findByUsuarioIdAndAtivoTrue(u.getId()).isPresent());
    }

    private static MensagemResposta mensagem(Mensagem m) {
        Servico s = m.getServico();
        ServicoMarcado marcado = s == null ? null
                : new ServicoMarcado(s.getId(), s.getTitulo(), s.getPreco(), s.getTipoCobranca(),
                        s.getPrestador().getUsuario().getNome());
        return new MensagemResposta(m.getId(), m.getAutor().getId(), m.getTexto(), marcado, m.getCriadoEm());
    }

    private Conversa buscarConversa(Usuario logado, Long id) {
        exigirLogado(logado);
        Conversa c = conversas.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "conversa não encontrada"));
        if (!c.participa(logado.getId())) {
            // 404 em vez de 403 para não revelar que a conversa existe
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "conversa não encontrada");
        }
        return c;
    }

    private static void exigirLogado(Usuario logado) {
        if (logado == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "entre na conta");
        }
    }
}
