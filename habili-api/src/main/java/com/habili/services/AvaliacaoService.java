package com.habili.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Avaliacao;
import com.habili.entidades.Contratacao;
import com.habili.entidades.PrestadorPerfil;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.CriterioAvaliacao;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.entidades.enums.TipoAvaliacao;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.AvaliacaoRecurso.AvaliacaoResposta;
import com.habili.recursos.AvaliacaoRecurso.AvaliacoesDoPrestadorResposta;
import com.habili.recursos.AvaliacaoRecurso.CriarRequisicao;
import com.habili.recursos.AvaliacaoRecurso.MinhaAvaliacaoResposta;
import com.habili.recursos.AvaliacaoRecurso.RespostaRequisicao;
import com.habili.recursos.AvaliacaoRecurso.ResumoAvaliacoes;
import com.habili.repositorios.AvaliacaoRepositorio;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;

/**
 * Avaliações verificadas e mútuas. Só uma contratação CONCLUIDA gera avaliação e cada parte avalia uma vez.
 * Para evitar retaliação, a avaliação do cliente sobre o prestador só fica pública quando as duas partes já
 * avaliaram ou quando passa o prazo de liberação. A avaliação do prestador sobre o cliente nunca é pública.
 */
@Service
public class AvaliacaoService {

    // depois disso a avaliação do cliente fica pública mesmo que a outra parte não tenha avaliado
    public static final Duration PRAZO_LIBERACAO = Duration.ofDays(14);

    // prazo para avaliar depois da conclusão
    public static final Duration PRAZO_AVALIAR = Duration.ofDays(30);

    private final AvaliacaoRepositorio avaliacoes;
    private final ContratacaoRepositorio contratacoes;
    private final PrestadorPerfilRepositorio prestadores;

    public AvaliacaoService(AvaliacaoRepositorio avaliacoes, ContratacaoRepositorio contratacoes,
            PrestadorPerfilRepositorio prestadores) {
        this.avaliacoes = avaliacoes;
        this.contratacoes = contratacoes;
        this.prestadores = prestadores;
    }

    // ------------------------------------------------------------------ avaliar

    @Transactional
    public AvaliacaoResposta criar(Long contratacaoId, CriarRequisicao requisicao, Usuario logado) {
        Contratacao contratacao = buscarContratacao(contratacaoId);
        TipoAvaliacao tipo = tipoDoLogado(contratacao, logado);
        if (contratacao.getStatus() != StatusContratacao.CONCLUIDA) {
            throw regra("só é possível avaliar uma contratação concluída");
        }
        if (prazoDeAvaliarPassou(contratacao)) {
            throw regra("o prazo para avaliar esta contratação terminou");
        }
        if (avaliacoes.findByContratacaoIdAndAvaliadorId(contratacaoId, logado.getId()).isPresent()) {
            throw regra("você já avaliou esta contratação");
        }
        Map<CriterioAvaliacao, Integer> notas = validarNotas(tipo, requisicao.notas());

        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setContratacao(contratacao);
        avaliacao.setAvaliador(logado);
        avaliacao.setAvaliado(tipo == TipoAvaliacao.CLIENTE_AVALIA_PRESTADOR
                ? contratacao.getServico().getPrestador().getUsuario() : contratacao.getCliente());
        avaliacao.setTipo(tipo);
        avaliacao.setNotas(new HashMap<>(notas));
        avaliacao.setNotaGeral(media(notas.values()));
        String comentario = requisicao.comentario() == null ? null : requisicao.comentario().trim();
        avaliacao.setComentario(comentario == null || comentario.isEmpty() ? null : comentario);
        avaliacoes.save(avaliacao);
        return AvaliacaoResposta.de(avaliacao);
    }

    // situação da avaliação desta contratação para quem está logado
    @Transactional(readOnly = true)
    public MinhaAvaliacaoResposta minha(Long contratacaoId, Usuario logado) {
        Contratacao contratacao = buscarContratacao(contratacaoId);
        TipoAvaliacao tipo = tipoDoLogado(contratacao, logado);
        Avaliacao minha = avaliacoes.findByContratacaoIdAndAvaliadorId(contratacaoId, logado.getId()).orElse(null);
        Long outroId = tipo == TipoAvaliacao.CLIENTE_AVALIA_PRESTADOR
                ? contratacao.getServico().getPrestador().getUsuario().getId() : contratacao.getCliente().getId();
        Avaliacao outra = avaliacoes.findByContratacaoIdAndAvaliadorId(contratacaoId, outroId).orElse(null);

        boolean concluida = contratacao.getStatus() == StatusContratacao.CONCLUIDA;
        String motivo = null;
        if (!concluida) {
            motivo = "a contratação ainda não foi concluída";
        } else if (minha != null) {
            motivo = "você já avaliou esta contratação";
        } else if (prazoDeAvaliarPassou(contratacao)) {
            motivo = "o prazo para avaliar terminou";
        }
        // a avaliação da outra parte só aparece depois de liberada (as duas avaliaram ou passou o prazo)
        AvaliacaoResposta daOutraParte = null;
        if (outra != null && (minha != null || prazoDeLiberacaoPassou(contratacao))) {
            daOutraParte = AvaliacaoResposta.de(outra);
        }
        boolean aguardando = minha != null && outra == null && !prazoDeLiberacaoPassou(contratacao);
        LocalDateTime liberadaEm = minha != null && outra == null
                ? contratacao.getAtualizadoEm().plus(PRAZO_LIBERACAO) : null;
        return new MinhaAvaliacaoResposta(motivo == null, motivo, tipo, CriterioAvaliacao.de(tipo),
                minha == null ? null : AvaliacaoResposta.de(minha), daOutraParte, aguardando, liberadaEm);
    }

    // contratações concluídas, dentro do prazo, que o usuário ainda não avaliou
    @Transactional(readOnly = true)
    public List<Long> pendentes(Usuario logado) {
        Set<Long> jaAvaliadas = new HashSet<>(avaliacoes.contratacoesAvaliadasPor(logado.getId()));
        List<Long> ids = new ArrayList<>();
        for (Contratacao c : contratacoes.filtrar(logado.getId(), true, true, null)) {
            if (c.getStatus() == StatusContratacao.CONCLUIDA && !jaAvaliadas.contains(c.getId())
                    && !prazoDeAvaliarPassou(c)) {
                ids.add(c.getId());
            }
        }
        return ids;
    }

    // ------------------------------------------------------------------ resposta do prestador

    @Transactional
    public AvaliacaoResposta responder(Long avaliacaoId, RespostaRequisicao requisicao, Usuario logado) {
        Avaliacao avaliacao = avaliacoes.findById(avaliacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "avaliação não encontrada"));
        // quem foi avaliado (prestador ou cliente) pode responder uma vez
        if (!avaliacao.getAvaliado().getId().equals(logado.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "só quem foi avaliado pode responder a esta avaliação");
        }
        if (!liberada(avaliacao)) {
            throw regra("a avaliação ainda não foi liberada: ela aparece quando você avaliar o cliente ou quando passar o prazo");
        }
        if (avaliacao.getResposta() != null) {
            throw regra("esta avaliação já foi respondida");
        }
        avaliacao.setResposta(requisicao.texto().trim());
        avaliacao.setRespostaEm(LocalDateTime.now(ContratacaoService.FUSO));
        avaliacoes.save(avaliacao);
        return AvaliacaoResposta.de(avaliacao);
    }

    // ------------------------------------------------------------------ vitrine pública

    // avaliações públicas (liberadas) de um prestador e o resumo de notas
    @Transactional(readOnly = true)
    public AvaliacoesDoPrestadorResposta doPrestador(Long prestadorId) {
        PrestadorPerfil prestador = prestadores.findByIdAndAtivoTrue(prestadorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "profissional não encontrado"));
        return publicas(prestador.getUsuario().getId(), TipoAvaliacao.CLIENTE_AVALIA_PRESTADOR);
    }

    // avaliações públicas (liberadas) que o prestador fez de um cliente, e o resumo de notas do cliente
    @Transactional(readOnly = true)
    public AvaliacoesDoPrestadorResposta doCliente(Long usuarioId) {
        return publicas(usuarioId, TipoAvaliacao.PRESTADOR_AVALIA_CLIENTE);
    }

    private AvaliacoesDoPrestadorResposta publicas(Long usuarioId, TipoAvaliacao tipo) {
        List<Avaliacao> liberadas = avaliacoes.findByTipoAndAvaliadoIdOrderByCriadoEmDescIdDesc(tipo, usuarioId)
                .stream().filter(this::liberada).toList();
        return new AvaliacoesDoPrestadorResposta(resumir(liberadas),
                liberadas.stream().map(AvaliacaoResposta::de).toList());
    }

    // nota média e total de avaliações públicas de cada prestador, pelo id do usuário
    @Transactional(readOnly = true)
    public Map<Long, ResumoAvaliacoes> resumosPorUsuario() {
        return resumosPorUsuario(TipoAvaliacao.CLIENTE_AVALIA_PRESTADOR);
    }

    // nota média e total de avaliações públicas recebidas por usuário, para um tipo de avaliação
    @Transactional(readOnly = true)
    public Map<Long, ResumoAvaliacoes> resumosPorUsuario(TipoAvaliacao tipo) {
        Set<Long> comRetorno = new HashSet<>(avaliacoes.contratacoesComTipo(tipo.oposto()));
        Map<Long, List<Avaliacao>> porUsuario = new HashMap<>();
        for (Avaliacao a : avaliacoes.findByTipo(tipo)) {
            if (comRetorno.contains(a.getContratacao().getId()) || prazoDeLiberacaoPassou(a.getContratacao())) {
                porUsuario.computeIfAbsent(a.getAvaliado().getId(), k -> new ArrayList<>()).add(a);
            }
        }
        Map<Long, ResumoAvaliacoes> resumos = new HashMap<>();
        porUsuario.forEach((usuarioId, lista) -> resumos.put(usuarioId, resumir(lista)));
        return resumos;
    }

    // ------------------------------------------------------------------ regras internas

    // pública quando a outra parte também avaliou ou o prazo de liberação passou
    private boolean liberada(Avaliacao avaliacao) {
        return avaliacoes.existsByContratacaoIdAndTipo(avaliacao.getContratacao().getId(), avaliacao.getTipo().oposto())
                || prazoDeLiberacaoPassou(avaliacao.getContratacao());
    }

    private static boolean prazoDeLiberacaoPassou(Contratacao contratacao) {
        return agora().isAfter(contratacao.getAtualizadoEm().plus(PRAZO_LIBERACAO));
    }

    private static boolean prazoDeAvaliarPassou(Contratacao contratacao) {
        return agora().isAfter(contratacao.getAtualizadoEm().plus(PRAZO_AVALIAR));
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now(ContratacaoService.FUSO);
    }

    private Contratacao buscarContratacao(Long id) {
        return contratacoes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "contratação não encontrada"));
    }

    // cliente avalia o prestador e o prestador avalia o cliente; mais ninguém avalia
    private static TipoAvaliacao tipoDoLogado(Contratacao contratacao, Usuario logado) {
        if (contratacao.getCliente().getId().equals(logado.getId())) {
            return TipoAvaliacao.CLIENTE_AVALIA_PRESTADOR;
        }
        if (contratacao.getServico().getPrestador().getUsuario().getId().equals(logado.getId())) {
            return TipoAvaliacao.PRESTADOR_AVALIA_CLIENTE;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "só o cliente e o prestador da contratação podem avaliar");
    }

    // exige exatamente os critérios do tipo, cada um de 1 a 5
    private static Map<CriterioAvaliacao, Integer> validarNotas(TipoAvaliacao tipo,
            Map<CriterioAvaliacao, Integer> recebidas) {
        List<CriterioAvaliacao> exigidos = CriterioAvaliacao.de(tipo);
        Map<CriterioAvaliacao, Integer> notas = new EnumMap<>(CriterioAvaliacao.class);
        for (CriterioAvaliacao criterio : recebidas.keySet()) {
            if (!exigidos.contains(criterio)) {
                throw regra("critério não usado nesta avaliação: " + criterio);
            }
        }
        for (CriterioAvaliacao criterio : exigidos) {
            Integer nota = recebidas.get(criterio);
            if (nota == null) {
                throw regra("falta a nota do critério " + criterio);
            }
            if (nota < 1 || nota > 5) {
                throw regra("a nota de " + criterio + " deve ser de 1 a 5");
            }
            notas.put(criterio, nota);
        }
        return notas;
    }

    // média com 2 casas
    static BigDecimal media(java.util.Collection<Integer> valores) {
        if (valores.isEmpty()) {
            return BigDecimal.ZERO.setScale(2);
        }
        int soma = 0;
        for (Integer valor : valores) {
            soma += valor;
        }
        return BigDecimal.valueOf(soma).divide(BigDecimal.valueOf(valores.size()), 2, RoundingMode.HALF_UP);
    }

    private static ResumoAvaliacoes resumir(List<Avaliacao> lista) {
        if (lista.isEmpty()) {
            return new ResumoAvaliacoes(null, 0, Map.of());
        }
        BigDecimal soma = BigDecimal.ZERO;
        Map<CriterioAvaliacao, BigDecimal> somaPorCriterio = new EnumMap<>(CriterioAvaliacao.class);
        Map<CriterioAvaliacao, Integer> contagem = new EnumMap<>(CriterioAvaliacao.class);
        for (Avaliacao a : lista) {
            soma = soma.add(a.getNotaGeral());
            for (Map.Entry<CriterioAvaliacao, Integer> nota : a.getNotas().entrySet()) {
                somaPorCriterio.merge(nota.getKey(), BigDecimal.valueOf(nota.getValue()), BigDecimal::add);
                contagem.merge(nota.getKey(), 1, Integer::sum);
            }
        }
        Map<CriterioAvaliacao, BigDecimal> medias = new EnumMap<>(CriterioAvaliacao.class);
        somaPorCriterio.forEach((criterio, total) -> medias.put(criterio,
                total.divide(BigDecimal.valueOf(contagem.get(criterio)), 2, RoundingMode.HALF_UP)));
        return new ResumoAvaliacoes(soma.divide(BigDecimal.valueOf(lista.size()), 2, RoundingMode.HALF_UP),
                lista.size(), medias);
    }

    private static RegraNegocioException regra(String mensagem) {
        return new RegraNegocioException(mensagem);
    }
}
