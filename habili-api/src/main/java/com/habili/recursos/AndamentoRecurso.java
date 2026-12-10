package com.habili.recursos;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.Andamento;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.EtapaAndamento;
import com.habili.services.AndamentoService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// TRACK: o prestador registra as etapas do serviço; cliente e prestador acompanham
@RestController
public class AndamentoRecurso {

    public record AndamentoRequisicao(@NotNull(message = "informe a etapa") EtapaAndamento etapa,
            @Size(max = 300) String nota) {
    }

    public record AndamentoResposta(Long id, EtapaAndamento etapa, String nota, LocalDateTime criadoEm) {
        public static AndamentoResposta de(Andamento a) {
            return new AndamentoResposta(a.getId(), a.getEtapa(), a.getNota(), a.getCriadoEm());
        }
    }

    // etapas já registradas e as etapas que o prestador pode registrar agora
    public record LinhaDoTempo(List<AndamentoResposta> etapas, List<EtapaAndamento> proximas) {
    }

    private final AndamentoService service;

    public AndamentoRecurso(AndamentoService service) {
        this.service = service;
    }

    @GetMapping("/contratacoes/{id}/andamento")
    public LinhaDoTempo listar(@PathVariable Long id, @AuthenticationPrincipal Usuario logado) {
        return service.listar(id, logado);
    }

    @PostMapping("/contratacoes/{id}/andamento")
    @ResponseStatus(HttpStatus.CREATED)
    public AndamentoResposta registrar(@PathVariable Long id, @Valid @RequestBody AndamentoRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.registrar(id, requisicao, logado);
    }
}
