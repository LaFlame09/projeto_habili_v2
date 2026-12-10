package com.habili.recursos;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.habili.entidades.PortfolioItem;
import com.habili.entidades.Usuario;
import com.habili.recursos.AvaliacaoRecurso.AvaliacaoResposta;
import com.habili.services.ArmazenamentoService;
import com.habili.services.FotosService;

// uploads (multipart): foto de perfil, portfólio do prestador e fotos nas avaliações
@RestController
public class FotosRecurso {

    public record PortfolioResposta(Long id, String url, String legenda, boolean origemAvaliacao,
            LocalDateTime criadoEm) {
        public static PortfolioResposta de(PortfolioItem i) {
            return new PortfolioResposta(i.getId(), ArmazenamentoService.url(i.getArquivo()), i.getLegenda(),
                    i.isOrigemAvaliacao(), i.getCriadoEm());
        }
    }

    public record LegendaRequisicao(@jakarta.validation.constraints.Size(max = 200) String legenda) {
    }

    public record DaAvaliacaoRequisicao(@jakarta.validation.constraints.NotNull Long avaliacaoId,
            @jakarta.validation.constraints.NotBlank String url) {
    }

    // foto enviada por um cliente numa avaliação; o prestador decide se ela entra no portfólio
    public record FotoDeAvaliacao(Long avaliacaoId, String url, String autor, java.math.BigDecimal nota,
            String servico, boolean noPortfolio) {
    }

    private final FotosService service;

    public FotosRecurso(FotosService service) {
        this.service = service;
    }

    // devolve o usuário atualizado (com fotoUrl)
    @PutMapping("/usuarios/{id}/foto")
    public Usuario trocarFoto(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
            @AuthenticationPrincipal Usuario logado) {
        return service.trocarFotoPerfil(id, arquivo, logado);
    }

    @DeleteMapping("/usuarios/{id}/foto")
    public Usuario removerFoto(@PathVariable Long id, @AuthenticationPrincipal Usuario logado) {
        return service.removerFotoPerfil(id, logado);
    }

    @GetMapping("/prestadores/{id}/portfolio")
    public List<PortfolioResposta> portfolio(@PathVariable Long id) {
        return service.portfolioPublico(id);
    }

    @PostMapping("/usuarios/{usuarioId}/prestador/portfolio")
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioResposta adicionar(@PathVariable Long usuarioId, @RequestParam("arquivo") MultipartFile arquivo,
            @RequestParam(value = "legenda", required = false) String legenda,
            @AuthenticationPrincipal Usuario logado) {
        return service.adicionarAoPortfolio(usuarioId, arquivo, legenda, logado);
    }

    @PutMapping("/usuarios/{usuarioId}/prestador/portfolio/{itemId}")
    public PortfolioResposta editarLegenda(@PathVariable Long usuarioId, @PathVariable Long itemId,
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody LegendaRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.editarLegenda(usuarioId, itemId, requisicao.legenda(), logado);
    }

    @GetMapping("/usuarios/{usuarioId}/prestador/portfolio/fotos-avaliacoes")
    public List<FotoDeAvaliacao> fotosDeAvaliacoes(@PathVariable Long usuarioId,
            @AuthenticationPrincipal Usuario logado) {
        return service.fotosDeAvaliacoes(usuarioId, logado);
    }

    @PostMapping("/usuarios/{usuarioId}/prestador/portfolio/avaliacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioResposta adicionarDeAvaliacao(@PathVariable Long usuarioId,
            @jakarta.validation.Valid @org.springframework.web.bind.annotation.RequestBody DaAvaliacaoRequisicao requisicao,
            @AuthenticationPrincipal Usuario logado) {
        return service.adicionarDeAvaliacao(usuarioId, requisicao.avaliacaoId(), requisicao.url(), logado);
    }

    @DeleteMapping("/usuarios/{usuarioId}/prestador/portfolio/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long usuarioId, @PathVariable Long itemId,
            @AuthenticationPrincipal Usuario logado) {
        service.removerDoPortfolio(usuarioId, itemId, logado);
    }

    @PostMapping("/avaliacoes/{id}/fotos")
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoResposta fotoDaAvaliacao(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
            @AuthenticationPrincipal Usuario logado) {
        return service.adicionarFotoNaAvaliacao(id, arquivo, logado);
    }
}
