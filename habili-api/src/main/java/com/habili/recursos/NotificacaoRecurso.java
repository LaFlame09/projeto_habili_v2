package com.habili.recursos;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.Usuario;
import com.habili.services.NotificacaoService;

// avisos do usuário logado (hoje: novos pedidos de serviço para o prestador)
@RestController
public class NotificacaoRecurso {

    // pedidosNovos: pendentes que o prestador ainda não viu; pedidosPendentes: todos os que aguardam resposta
    public record ResumoNotificacoes(long pedidosNovos, List<Long> pedidosNovosIds, long pedidosPendentes,
            long mensagensNaoLidas) {
    }

    private final NotificacaoService service;

    public NotificacaoRecurso(NotificacaoService service) {
        this.service = service;
    }

    @GetMapping("/notificacoes/resumo")
    public ResumoNotificacoes resumo(@AuthenticationPrincipal Usuario logado) {
        return service.resumo(logado);
    }

    @PostMapping("/notificacoes/pedidos-vistos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pedidosVistos(@AuthenticationPrincipal Usuario logado) {
        service.marcarPedidosVistos(logado);
    }
}
