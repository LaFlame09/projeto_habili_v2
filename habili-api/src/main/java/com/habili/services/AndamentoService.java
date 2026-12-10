package com.habili.services;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Andamento;
import com.habili.entidades.Contratacao;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.EtapaAndamento;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.AndamentoRecurso.AndamentoRequisicao;
import com.habili.recursos.AndamentoRecurso.AndamentoResposta;
import com.habili.recursos.AndamentoRecurso.LinhaDoTempo;
import com.habili.repositorios.AndamentoRepositorio;
import com.habili.repositorios.ContratacaoRepositorio;

import static com.habili.entidades.enums.EtapaAndamento.*;

/** TRACK: acompanhamento do serviço. Só o prestador registra, só enquanto a contratação está ACEITA. */
@Service
public class AndamentoService {

    // etapa atual (ou null no começo) -> etapas permitidas em seguida
    private static final Map<EtapaAndamento, List<EtapaAndamento>> SEGUINTES = new EnumMap<>(EtapaAndamento.class);
    static {
        SEGUINTES.put(A_CAMINHO, List.of(INICIADO));
        SEGUINTES.put(INICIADO, List.of(PAUSADO, FINALIZADO));
        SEGUINTES.put(PAUSADO, List.of(RETOMADO));
        SEGUINTES.put(RETOMADO, List.of(PAUSADO, FINALIZADO));
        SEGUINTES.put(FINALIZADO, List.of());
    }
    private static final List<EtapaAndamento> PRIMEIRAS = List.of(A_CAMINHO, INICIADO);

    private final AndamentoRepositorio andamentos;
    private final ContratacaoRepositorio contratacoes;

    public AndamentoService(AndamentoRepositorio andamentos, ContratacaoRepositorio contratacoes) {
        this.andamentos = andamentos;
        this.contratacoes = contratacoes;
    }

    /** Etapas permitidas depois da etapa atual (null = nada registrado ainda). */
    static List<EtapaAndamento> proximas(EtapaAndamento atual) {
        return atual == null ? PRIMEIRAS : SEGUINTES.get(atual);
    }

    @Transactional(readOnly = true)
    public LinhaDoTempo listar(Long contratacaoId, Usuario logado) {
        Contratacao c = buscar(contratacaoId);
        boolean prestador = ehPrestador(c, logado);
        if (!prestador && !ehCliente(c, logado)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "só o cliente e o prestador acompanham o serviço");
        }
        List<AndamentoResposta> etapas = andamentos.findByContratacaoIdOrderByCriadoEmAscIdAsc(contratacaoId).stream()
                .map(AndamentoResposta::de).toList();
        List<EtapaAndamento> proximas = List.of();
        if (prestador && c.getStatus() == StatusContratacao.ACEITA && !comecouAntes(c)) {
            proximas = proximas(etapas.isEmpty() ? null : etapas.get(etapas.size() - 1).etapa());
        }
        return new LinhaDoTempo(etapas, proximas);
    }

    @Transactional
    public AndamentoResposta registrar(Long contratacaoId, AndamentoRequisicao requisicao, Usuario logado) {
        Contratacao c = buscar(contratacaoId);
        if (!ehPrestador(c, logado)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "só o prestador registra o andamento");
        }
        if (c.getStatus() != StatusContratacao.ACEITA) {
            throw new RegraNegocioException("o andamento só pode ser registrado em uma contratação aceita");
        }
        if (comecouAntes(c)) {
            throw new RegraNegocioException("o serviço ainda não chegou na data de início");
        }
        Andamento ultimo = andamentos.findFirstByContratacaoIdOrderByCriadoEmDescIdDesc(contratacaoId);
        if (!proximas(ultimo == null ? null : ultimo.getEtapa()).contains(requisicao.etapa())) {
            throw new RegraNegocioException("etapa não permitida agora: " + requisicao.etapa());
        }
        String nota = requisicao.nota() == null ? null : requisicao.nota().trim();
        Andamento novo = andamentos.save(new Andamento(c, requisicao.etapa(), nota == null || nota.isEmpty() ? null : nota));
        return AndamentoResposta.de(novo);
    }

    private static boolean comecouAntes(Contratacao c) {
        return LocalDate.now(ContratacaoService.FUSO).isBefore(c.getDataInicio());
    }

    private Contratacao buscar(Long id) {
        return contratacoes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "contratação não encontrada"));
    }

    private static boolean ehCliente(Contratacao c, Usuario u) {
        return u != null && c.getCliente().getId().equals(u.getId());
    }

    private static boolean ehPrestador(Contratacao c, Usuario u) {
        return u != null && c.getServico().getPrestador().getUsuario().getId().equals(u.getId());
    }
}
