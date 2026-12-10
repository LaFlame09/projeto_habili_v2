package com.habili.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Avaliacao;
import com.habili.entidades.PortfolioItem;
import com.habili.entidades.PrestadorPerfil;
import com.habili.entidades.Usuario;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.AvaliacaoRecurso.AvaliacaoResposta;
import com.habili.recursos.FotosRecurso.FotoDeAvaliacao;
import com.habili.recursos.FotosRecurso.PortfolioResposta;
import com.habili.repositorios.AvaliacaoRepositorio;
import com.habili.repositorios.PortfolioItemRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.UsuarioRepositorio;
import com.habili.seguranca.Permissoes;

/** Foto de perfil, portfólio do prestador e fotos nas avaliações. As imagens ficam no ArmazenamentoService. */
@Service
public class FotosService {

    public static final int MAXIMO_PORTFOLIO = 12;
    public static final int MAXIMO_FOTOS_AVALIACAO = 3;

    private final ArmazenamentoService armazenamento;
    private final UsuarioRepositorio usuarios;
    private final PrestadorPerfilRepositorio prestadores;
    private final PortfolioItemRepositorio portfolio;
    private final AvaliacaoRepositorio avaliacoes;
    private final AvaliacaoService avaliacaoService;

    public FotosService(ArmazenamentoService armazenamento, UsuarioRepositorio usuarios,
            PrestadorPerfilRepositorio prestadores, PortfolioItemRepositorio portfolio,
            AvaliacaoRepositorio avaliacoes, AvaliacaoService avaliacaoService) {
        this.armazenamento = armazenamento;
        this.usuarios = usuarios;
        this.prestadores = prestadores;
        this.portfolio = portfolio;
        this.avaliacoes = avaliacoes;
        this.avaliacaoService = avaliacaoService;
    }

    // ------------------------------------------------------------------ foto de perfil

    @Transactional
    public Usuario trocarFotoPerfil(Long usuarioId, MultipartFile arquivo, Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        Usuario usuario = buscarUsuario(usuarioId);
        String novo = armazenamento.salvarImagem(arquivo);
        String antigo = usuario.getFotoPerfil();
        usuario.setFotoPerfil(novo);
        usuarios.save(usuario);
        armazenamento.excluir(antigo);
        return usuario;
    }

    @Transactional
    public Usuario removerFotoPerfil(Long usuarioId, Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        Usuario usuario = buscarUsuario(usuarioId);
        String antigo = usuario.getFotoPerfil();
        usuario.setFotoPerfil(null);
        usuarios.save(usuario);
        armazenamento.excluir(antigo);
        return usuario;
    }

    // ------------------------------------------------------------------ portfólio

    @Transactional(readOnly = true)
    public List<PortfolioResposta> portfolioPublico(Long prestadorId) {
        prestadores.findByIdAndAtivoTrue(prestadorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "profissional não encontrado"));
        return portfolio.findByPrestadorIdOrderByCriadoEmDescIdDesc(prestadorId).stream()
                .map(PortfolioResposta::de).toList();
    }

    @Transactional
    public PortfolioResposta adicionarAoPortfolio(Long usuarioId, MultipartFile arquivo, String legenda,
            Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        PrestadorPerfil prestador = prestadores.findByUsuarioIdAndAtivoTrue(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "perfil de prestador não encontrado"));
        if (portfolio.countByPrestadorId(prestador.getId()) >= MAXIMO_PORTFOLIO) {
            throw new RegraNegocioException("o portfólio aceita no máximo " + MAXIMO_PORTFOLIO + " fotos");
        }
        String texto = legenda == null ? null : legenda.trim();
        if (texto != null && texto.length() > 200) {
            throw new RegraNegocioException("a legenda deve ter no máximo 200 caracteres");
        }
        PortfolioItem item = new PortfolioItem();
        item.setPrestador(prestador);
        item.setArquivo(armazenamento.salvarImagem(arquivo));
        item.setLegenda(texto == null || texto.isEmpty() ? null : texto);
        portfolio.save(item);
        return PortfolioResposta.de(item);
    }

    @Transactional
    public void removerDoPortfolio(Long usuarioId, Long itemId, Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        PortfolioItem item = portfolio.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "foto não encontrada"));
        if (!item.getPrestador().getUsuario().getId().equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "foto não encontrada");
        }
        portfolio.delete(item);
        // foto vinda de avaliação continua pertencendo à avaliação
        if (!item.isOrigemAvaliacao()) {
            armazenamento.excluir(item.getArquivo());
        }
    }

    @Transactional
    public PortfolioResposta editarLegenda(Long usuarioId, Long itemId, String legenda, Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        PortfolioItem item = portfolio.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "foto não encontrada"));
        if (!item.getPrestador().getUsuario().getId().equals(usuarioId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "foto não encontrada");
        }
        String texto = legenda == null ? null : legenda.trim();
        item.setLegenda(texto == null || texto.isEmpty() ? null : texto);
        portfolio.save(item);
        return PortfolioResposta.de(item);
    }

    // fotos que clientes anexaram às avaliações públicas deste prestador
    @Transactional(readOnly = true)
    public List<FotoDeAvaliacao> fotosDeAvaliacoes(Long usuarioId, Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        PrestadorPerfil prestador = prestadorAtivo(usuarioId);
        java.util.Set<String> jaNoPortfolio = new java.util.HashSet<>();
        portfolio.findByPrestadorIdAndOrigemAvaliacaoTrue(prestador.getId())
                .forEach(i -> jaNoPortfolio.add(i.getArquivo()));
        List<FotoDeAvaliacao> fotos = new java.util.ArrayList<>();
        for (AvaliacaoResposta a : avaliacaoService.doPrestador(prestador.getId()).avaliacoes()) {
            for (String url : a.fotos()) {
                fotos.add(new FotoDeAvaliacao(a.id(), url, a.autor().nome(), a.notaGeral(), a.servico(),
                        jaNoPortfolio.contains(nomeDe(url))));
            }
        }
        return fotos;
    }

    @Transactional
    public PortfolioResposta adicionarDeAvaliacao(Long usuarioId, Long avaliacaoId, String url, Usuario logado) {
        Permissoes.exigirProprioOuAdmin(logado, usuarioId);
        PrestadorPerfil prestador = prestadorAtivo(usuarioId);
        String arquivo = nomeDe(url);
        AvaliacaoResposta origem = avaliacaoService.doPrestador(prestador.getId()).avaliacoes().stream()
                .filter(a -> a.id().equals(avaliacaoId) && a.fotos().stream().anyMatch(f -> nomeDe(f).equals(arquivo)))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "foto de avaliação não encontrada"));
        if (portfolio.existsByPrestadorIdAndArquivo(prestador.getId(), arquivo)) {
            throw new RegraNegocioException("esta foto já está no seu portfólio");
        }
        if (portfolio.countByPrestadorId(prestador.getId()) >= MAXIMO_PORTFOLIO) {
            throw new RegraNegocioException("o portfólio aceita no máximo " + MAXIMO_PORTFOLIO + " fotos");
        }
        PortfolioItem item = new PortfolioItem();
        item.setPrestador(prestador);
        item.setArquivo(arquivo);
        item.setOrigemAvaliacao(true);
        item.setLegenda("Avaliação de " + origem.autor().nome());
        portfolio.save(item);
        return PortfolioResposta.de(item);
    }

    private PrestadorPerfil prestadorAtivo(Long usuarioId) {
        return prestadores.findByUsuarioIdAndAtivoTrue(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "perfil de prestador não encontrado"));
    }

    private static String nomeDe(String url) {
        return url == null ? "" : url.substring(url.lastIndexOf('/') + 1);
    }

    // ------------------------------------------------------------------ fotos da avaliação

    // só o autor anexa fotos à própria avaliação, no máximo 3
    @Transactional
    public AvaliacaoResposta adicionarFotoNaAvaliacao(Long avaliacaoId, MultipartFile arquivo, Usuario logado) {
        Avaliacao avaliacao = avaliacoes.findById(avaliacaoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "avaliação não encontrada"));
        if (!avaliacao.getAvaliador().getId().equals(logado.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "só o autor da avaliação pode anexar fotos");
        }
        if (avaliacao.getFotos().size() >= MAXIMO_FOTOS_AVALIACAO) {
            throw new RegraNegocioException("a avaliação aceita no máximo " + MAXIMO_FOTOS_AVALIACAO + " fotos");
        }
        avaliacao.getFotos().add(armazenamento.salvarImagem(arquivo));
        avaliacoes.save(avaliacao);
        return AvaliacaoResposta.de(avaliacao);
    }

    private Usuario buscarUsuario(Long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "usuário não encontrado"));
    }
}
