package com.habili.recursos;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.habili.entidades.enums.TipoCobranca;
import com.habili.services.PrestadorPublicoService;

// vitrine pública de profissionais (páginas "Profissionais" e "Perfil do profissional")
@RestController
@RequestMapping("/prestadores")
public class PrestadorPublicoRecurso {

    // só dados que podem aparecer para qualquer visitante (sem e-mail, telefone ou documento)
    public record PrestadorPublicoResposta(Long id, Long usuarioId, String nome, String cidade, String uf,
            String biografia, Integer raioAtendimentoKm, boolean agendaCheia, boolean verificado,
            List<String> categorias, BigDecimal menorPreco, TipoCobranca tipoCobrancaMenorPreco,
            long servicosAtivos, long servicosConcluidos, LocalDateTime desde) {
    }

    private final PrestadorPublicoService service;

    public PrestadorPublicoRecurso(PrestadorPublicoService service) {
        this.service = service;
    }

    @GetMapping
    public List<PrestadorPublicoResposta> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public PrestadorPublicoResposta buscar(@PathVariable Long id) {
        return service.buscar(id);
    }
}
