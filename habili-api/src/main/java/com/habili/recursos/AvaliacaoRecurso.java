package com.habili.recursos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.Avaliacao;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.CriterioAvaliacao;
import com.habili.entidades.enums.TipoAvaliacao;
import com.habili.services.AvaliacaoService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

// endpoints de avaliação: só recebem a requisição e delegam ao AvaliacaoService
@RestController
public class AvaliacaoRecurso {

    // notas de 1 a 5 por critério (os critérios dependem de quem avalia) e comentário opcional
    public record CriarRequisicao(
            @NotEmpty(message = "informe as notas") Map<CriterioAvaliacao, Integer> notas,
            @Size(max = 1000) String comentario) {
    }

    public record RespostaRequisicao(
            @NotBlank @Size(min = 3, max = 500, message = "a resposta deve ter entre 3 e 500 caracteres") String texto) {
    }

    public record AutorResumo(Long id, String nome, String fotoUrl) {
    }

    public record AvaliacaoResposta(Long id, Long contratacaoId, TipoAvaliacao tipo, String servico, AutorResumo autor,
            Map<CriterioAvaliacao, Integer> notas, BigDecimal notaGeral, String comentario, String resposta,
            LocalDateTime respostaEm, LocalDateTime criadoEm, List<String> fotos) {

        // nome do autor abreviado ("Miguel S.") para não expor o nome completo em listas públicas
        public static AvaliacaoResposta de(Avaliacao a) {
            Map<CriterioAvaliacao, Integer> notas = new EnumMap<>(CriterioAvaliacao.class);
            notas.putAll(a.getNotas());
            return new AvaliacaoResposta(a.getId(), a.getContratacao().getId(), a.getTipo(),
                    a.getContratacao().getServico().getTitulo(),
                    new AutorResumo(a.getAvaliador().getId(), abreviar(a.getAvaliador().getNome()), a.getAvaliador().getFotoUrl()), notas,
                    a.getNotaGeral(), a.getComentario(), a.getResposta(), a.getRespostaEm(), a.getCriadoEm(),
                    a.getFotos().stream().map(com.habili.services.ArmazenamentoService::url).toList());
        }

        public static String abreviar(String nome) {
            String[] partes = nome == null ? new String[0] : nome.trim().split("\\s+");
            if (partes.length == 0 || partes[0].isEmpty()) {
                return "Usuário";
            }
            return partes.length == 1 ? partes[0] : partes[0] + " " + partes[partes.length - 1].charAt(0) + ".";
        }
    }

    // situação da avaliação de uma contratação para quem está logado
    public record MinhaAvaliacaoResposta(boolean podeAvaliar, String motivo, TipoAvaliacao tipo,
            List<CriterioAvaliacao> criterios, AvaliacaoResposta minha, AvaliacaoResposta daOutraParte,
            boolean aguardandoOutraParte, LocalDateTime liberadaEm) {
    }

    public record ResumoAvaliacoes(BigDecimal notaMedia, long total, Map<CriterioAvaliacao, BigDecimal> mediasPorCriterio) {
    }

    public record AvaliacoesDoPrestadorResposta(ResumoAvaliacoes resumo, List<AvaliacaoResposta> avaliacoes) {
    }

    private final AvaliacaoService service;

    public AvaliacaoRecurso(AvaliacaoService service) {
        this.service = service;
    }

    @PostMapping("/contratacoes/{id}/avaliacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoResposta criar(@PathVariable Long id, @Valid @RequestBody CriarRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.criar(id, requisicao, logado);
    }

    @GetMapping("/contratacoes/{id}/avaliacoes")
    public MinhaAvaliacaoResposta minha(@PathVariable Long id, @AuthenticationPrincipal Usuario logado) {
        return service.minha(id, logado);
    }

    // ids das contratações concluídas que o usuário ainda pode avaliar
    @GetMapping("/avaliacoes/pendentes")
    public List<Long> pendentes(@AuthenticationPrincipal Usuario logado) {
        return service.pendentes(logado);
    }

    // o prestador responde publicamente à avaliação que recebeu
    @PutMapping("/avaliacoes/{id}/resposta")
    public AvaliacaoResposta responder(@PathVariable Long id, @Valid @RequestBody RespostaRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.responder(id, requisicao, logado);
    }
}
