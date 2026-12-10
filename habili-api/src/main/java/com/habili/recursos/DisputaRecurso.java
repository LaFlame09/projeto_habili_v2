package com.habili.recursos;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.Disputa;
import com.habili.entidades.DisputaMensagem;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.MotivoDisputa;
import com.habili.entidades.enums.StatusDisputa;
import com.habili.services.DisputaService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// RESOLVE: cliente ou prestador abre um problema sobre a contratação; a equipe HABILI (ADMIN) encerra
@RestController
public class DisputaRecurso {

    public record AbrirRequisicao(@NotNull(message = "informe o motivo") MotivoDisputa motivo,
            @NotBlank @Size(min = 10, max = 1000, message = "a descrição deve ter entre 10 e 1000 caracteres") String descricao) {
    }

    public record MensagemRequisicao(@NotBlank @Size(max = 1000) String texto) {
    }

    public record ResolucaoRequisicao(@NotBlank @Size(min = 5, max = 1000, message = "a resolução deve ter entre 5 e 1000 caracteres") String resolucao) {
    }

    public record PessoaResumo(Long id, String nome) {
    }

    public record DisputaResposta(Long id, Long contratacaoId, String servico, PessoaResumo cliente,
            PessoaResumo prestador, PessoaResumo abertaPor, MotivoDisputa motivo, String descricao,
            StatusDisputa status, String resolucao, LocalDateTime resolvidaEm, LocalDateTime criadoEm) {

        public static DisputaResposta de(Disputa d) {
            var c = d.getContratacao();
            var prestador = c.getServico().getPrestador().getUsuario();
            return new DisputaResposta(d.getId(), c.getId(), c.getServico().getTitulo(),
                    new PessoaResumo(c.getCliente().getId(), c.getCliente().getNome()),
                    new PessoaResumo(prestador.getId(), prestador.getNome()),
                    new PessoaResumo(d.getAbertaPor().getId(), d.getAbertaPor().getNome()), d.getMotivo(),
                    d.getDescricao(), d.getStatus(), d.getResolucao(), d.getResolvidaEm(), d.getCriadoEm());
        }
    }

    public record MensagemResposta(Long id, PessoaResumo autor, String texto, LocalDateTime criadoEm) {
        public static MensagemResposta de(DisputaMensagem m) {
            return new MensagemResposta(m.getId(), new PessoaResumo(m.getAutor().getId(), m.getAutor().getNome()),
                    m.getTexto(), m.getCriadoEm());
        }
    }

    public record DisputaDetalhe(DisputaResposta disputa, List<MensagemResposta> mensagens) {
    }

    // situação da disputa de uma contratação para quem está logado
    public record SituacaoDisputa(boolean podeAbrir, String motivoBloqueio, DisputaDetalhe atual) {
    }

    private final DisputaService service;

    public DisputaRecurso(DisputaService service) {
        this.service = service;
    }

    @GetMapping("/contratacoes/{id}/disputa")
    public SituacaoDisputa situacao(@PathVariable Long id, @AuthenticationPrincipal Usuario logado) {
        return service.situacao(id, logado);
    }

    @PostMapping("/contratacoes/{id}/disputa")
    @ResponseStatus(HttpStatus.CREATED)
    public DisputaDetalhe abrir(@PathVariable Long id, @Valid @RequestBody AbrirRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.abrir(id, requisicao, logado);
    }

    @PostMapping("/contratacoes/{id}/disputa/mensagens")
    @ResponseStatus(HttpStatus.CREATED)
    public DisputaDetalhe mensagem(@PathVariable Long id, @Valid @RequestBody MensagemRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.mensagem(id, requisicao, logado);
    }

    // --- só ADMIN (ver SegurancaConfig) ---

    @GetMapping("/disputas")
    public List<DisputaResposta> abertas() {
        return service.abertas();
    }

    @GetMapping("/disputas/{id}")
    public DisputaDetalhe detalhe(@PathVariable Long id) {
        return service.detalhe(id);
    }

    @PutMapping("/disputas/{id}/resolucao")
    public DisputaDetalhe resolver(@PathVariable Long id, @Valid @RequestBody ResolucaoRequisicao requisicao) {
        return service.resolver(id, requisicao);
    }
}
