package com.habili.recursos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.Usuario;
import com.habili.recursos.AvaliacaoRecurso.AvaliacoesDoPrestadorResposta;
import com.habili.services.ClientePublicoService;
import com.habili.services.NivelProfissional;

// perfil de reputação do cliente, visível para quem está logado (prestadores avaliam clientes e vice-versa)
@RestController
public class ClientePublicoRecurso {

    public record ClientePerfilResposta(Long usuarioId, String nome, String fotoUrl, String cidade, String uf,
            LocalDateTime desde, long contratacoesConcluidas, long cancelamentos, BigDecimal notaMedia,
            long totalAvaliacoes, int nivelNumero, String nivel, boolean tambemPrestador) {
    }

    private final ClientePublicoService service;

    public ClientePublicoRecurso(ClientePublicoService service) {
        this.service = service;
    }

    @GetMapping("/clientes/{usuarioId}/perfil")
    public ClientePerfilResposta perfil(@PathVariable Long usuarioId, @AuthenticationPrincipal Usuario logado) {
        return service.perfil(usuarioId, logado);
    }

    // avaliações que prestadores deram ao cliente (só as já liberadas)
    @GetMapping("/clientes/{usuarioId}/avaliacoes")
    public AvaliacoesDoPrestadorResposta avaliacoes(@PathVariable Long usuarioId) {
        return service.avaliacoes(usuarioId);
    }

    @GetMapping("/clientes/{usuarioId}/nivel")
    public NivelProfissional.Detalhe nivel(@PathVariable Long usuarioId) {
        return service.nivel(usuarioId);
    }
}
