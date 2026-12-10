package com.habili.recursos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.enums.TipoCobranca;
import com.habili.entidades.Usuario;
import com.habili.services.ChatService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// chat entre quaisquer duas pessoas (cliente com cliente, cliente com prestador, prestador com prestador)
@RestController
public class ChatRecurso {

    public record PessoaChat(Long id, String nome, String fotoUrl, String cidade, String uf, boolean prestador) {
    }

    public record ServicoMarcado(Long id, String titulo, BigDecimal preco, TipoCobranca tipoCobranca,
            String prestador) {
    }

    public record MensagemResposta(Long id, Long autorId, String texto, ServicoMarcado servico,
            LocalDateTime criadoEm) {
    }

    public record ConversaResumo(Long id, PessoaChat outro, MensagemResposta ultima, long naoLidas,
            LocalDateTime atualizadaEm) {
    }

    public record AbrirRequisicao(@NotNull(message = "informe a pessoa") Long usuarioId) {
    }

    public record EnviarRequisicao(@NotBlank(message = "escreva a mensagem") @Size(max = 2000, message = "a mensagem deve ter no máximo 2000 caracteres") String texto,
            Long servicoId) {
    }

    private final ChatService service;

    public ChatRecurso(ChatService service) {
        this.service = service;
    }

    @GetMapping("/conversas")
    public List<ConversaResumo> conversas(@AuthenticationPrincipal Usuario logado) {
        return service.conversas(logado);
    }

    // abre (ou retoma) a conversa com outra pessoa
    @PostMapping("/conversas")
    public ConversaResumo abrir(@Valid @RequestBody AbrirRequisicao requisicao, @AuthenticationPrincipal Usuario logado) {
        return service.abrir(logado, requisicao.usuarioId());
    }

    // sem "apos": as últimas 100 mensagens; com "apos": só as mais novas que aquele id (para atualizar a conversa)
    @GetMapping("/conversas/{id}/mensagens")
    public List<MensagemResposta> mensagens(@PathVariable Long id,
            @RequestParam(value = "apos", required = false) Long apos, @AuthenticationPrincipal Usuario logado) {
        return service.mensagens(logado, id, apos);
    }

    @PostMapping("/conversas/{id}/mensagens")
    @ResponseStatus(HttpStatus.CREATED)
    public MensagemResposta enviar(@PathVariable Long id, @Valid @RequestBody EnviarRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.enviar(logado, id, requisicao);
    }

    @PostMapping("/conversas/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lida(@PathVariable Long id, @AuthenticationPrincipal Usuario logado) {
        service.marcarLida(logado, id);
    }

    // procura pessoas pelo nome para começar uma conversa (mínimo 2 letras)
    @GetMapping("/conversas/pessoas")
    public List<PessoaChat> pessoas(@RequestParam("q") String q, @AuthenticationPrincipal Usuario logado) {
        return service.pessoas(logado, q);
    }
}
