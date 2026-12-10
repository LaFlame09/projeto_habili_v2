package com.habili.services;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Contratacao;
import com.habili.entidades.Disputa;
import com.habili.entidades.DisputaMensagem;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.entidades.enums.StatusDisputa;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.DisputaRecurso.AbrirRequisicao;
import com.habili.recursos.DisputaRecurso.DisputaDetalhe;
import com.habili.recursos.DisputaRecurso.DisputaResposta;
import com.habili.recursos.DisputaRecurso.MensagemRequisicao;
import com.habili.recursos.DisputaRecurso.MensagemResposta;
import com.habili.recursos.DisputaRecurso.ResolucaoRequisicao;
import com.habili.recursos.DisputaRecurso.SituacaoDisputa;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.DisputaMensagemRepositorio;
import com.habili.repositorios.DisputaRepositorio;

/**
 * RESOLVE: uma disputa pode ser aberta por cliente ou prestador enquanto a contratação está ACEITA ou até 7 dias
 * depois de CONCLUIDA. Só uma disputa aberta por contratação. As partes trocam mensagens e a equipe (ADMIN) encerra
 * com uma resolução. O status da contratação não muda: a disputa corre em paralelo.
 */
@Service
public class DisputaService {

    public static final Duration PRAZO_ABRIR = Duration.ofDays(7);

    private final DisputaRepositorio disputas;
    private final DisputaMensagemRepositorio mensagens;
    private final ContratacaoRepositorio contratacoes;

    public DisputaService(DisputaRepositorio disputas, DisputaMensagemRepositorio mensagens,
            ContratacaoRepositorio contratacoes) {
        this.disputas = disputas;
        this.mensagens = mensagens;
        this.contratacoes = contratacoes;
    }

    @Transactional(readOnly = true)
    public SituacaoDisputa situacao(Long contratacaoId, Usuario logado) {
        Contratacao c = buscarContratacao(contratacaoId);
        exigirParte(c, logado);
        Disputa ultima = disputas.findFirstByContratacaoIdOrderByIdDesc(contratacaoId).orElse(null);
        String bloqueio = motivoDeNaoPoderAbrir(c);
        return new SituacaoDisputa(bloqueio == null, bloqueio, ultima == null ? null : detalhar(ultima));
    }

    @Transactional
    public DisputaDetalhe abrir(Long contratacaoId, AbrirRequisicao requisicao, Usuario logado) {
        Contratacao c = buscarContratacao(contratacaoId);
        exigirParte(c, logado);
        String bloqueio = motivoDeNaoPoderAbrir(c);
        if (bloqueio != null) {
            throw new RegraNegocioException(bloqueio);
        }
        Disputa d = new Disputa();
        d.setContratacao(c);
        d.setAbertaPor(logado);
        d.setMotivo(requisicao.motivo());
        d.setDescricao(requisicao.descricao().trim());
        disputas.save(d);
        return detalhar(d);
    }

    @Transactional
    public DisputaDetalhe mensagem(Long contratacaoId, MensagemRequisicao requisicao, Usuario logado) {
        Contratacao c = buscarContratacao(contratacaoId);
        exigirParte(c, logado);
        Disputa d = disputas.findFirstByContratacaoIdOrderByIdDesc(contratacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "não há disputa nesta contratação"));
        if (d.getStatus() != StatusDisputa.ABERTA) {
            throw new RegraNegocioException("a disputa já foi resolvida");
        }
        mensagens.save(new DisputaMensagem(d, logado, requisicao.texto().trim()));
        return detalhar(d);
    }

    // ------------------------------------------------------------------ ADMIN

    @Transactional(readOnly = true)
    public List<DisputaResposta> abertas() {
        return disputas.findByStatusOrderByCriadoEmAscIdAsc(StatusDisputa.ABERTA).stream()
                .map(DisputaResposta::de).toList();
    }

    @Transactional(readOnly = true)
    public DisputaDetalhe detalhe(Long id) {
        return detalhar(buscarDisputa(id));
    }

    @Transactional
    public DisputaDetalhe resolver(Long id, ResolucaoRequisicao requisicao) {
        Disputa d = buscarDisputa(id);
        if (d.getStatus() == StatusDisputa.RESOLVIDA) {
            throw new RegraNegocioException("a disputa já foi resolvida");
        }
        d.setStatus(StatusDisputa.RESOLVIDA);
        d.setResolucao(requisicao.resolucao().trim());
        d.setResolvidaEm(LocalDateTime.now(ContratacaoService.FUSO));
        disputas.save(d);
        return detalhar(d);
    }

    // ------------------------------------------------------------------ regras

    private String motivoDeNaoPoderAbrir(Contratacao c) {
        if (disputas.existsByContratacaoIdAndStatus(c.getId(), StatusDisputa.ABERTA)) {
            return "já existe uma disputa aberta nesta contratação";
        }
        if (c.getStatus() == StatusContratacao.CONCLUIDA) {
            if (LocalDateTime.now(ContratacaoService.FUSO).isAfter(c.getAtualizadoEm().plus(PRAZO_ABRIR))) {
                return "o prazo para abrir uma disputa terminou";
            }
            return null;
        }
        return c.getStatus() == StatusContratacao.ACEITA ? null
                : "só é possível abrir disputa em contratação aceita ou concluída";
    }

    private DisputaDetalhe detalhar(Disputa d) {
        return new DisputaDetalhe(DisputaResposta.de(d),
                mensagens.findByDisputaIdOrderByCriadoEmAscIdAsc(d.getId()).stream().map(MensagemResposta::de).toList());
    }

    private Disputa buscarDisputa(Long id) {
        return disputas.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "disputa não encontrada"));
    }

    private Contratacao buscarContratacao(Long id) {
        return contratacoes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "contratação não encontrada"));
    }

    private static void exigirParte(Contratacao c, Usuario u) {
        boolean parte = u != null && (c.getCliente().getId().equals(u.getId())
                || c.getServico().getPrestador().getUsuario().getId().equals(u.getId()));
        if (!parte) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "só o cliente e o prestador da contratação");
        }
    }
}
