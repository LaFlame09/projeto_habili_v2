package com.habili.services;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Usuario;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.entidades.enums.StatusUsuario;
import com.habili.entidades.enums.TipoAvaliacao;
import com.habili.recursos.AvaliacaoRecurso.AvaliacaoResposta;
import com.habili.recursos.AvaliacaoRecurso.AvaliacoesDoPrestadorResposta;
import com.habili.recursos.AvaliacaoRecurso.ResumoAvaliacoes;
import com.habili.recursos.ClientePublicoRecurso.ClientePerfilResposta;
import com.habili.repositorios.ContratacaoHistoricoRepositorio;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.UsuarioRepositorio;

/**
 * Reputação do cliente (RECIPROCITY): perfil, nível e as avaliações que os prestadores deram a ele.
 * O nível usa as mesmas regras do profissional (NivelProfissional), com os números do cliente:
 * contratações concluídas, avaliações recebidas dos prestadores, nota média e taxa de conclusão
 * (descontando o que o próprio cliente cancelou).
 */
@Service
public class ClientePublicoService {

    private final UsuarioRepositorio usuarios;
    private final ContratacaoRepositorio contratacoes;
    private final ContratacaoHistoricoRepositorio historico;
    private final AvaliacaoService avaliacoes;
    private final PrestadorPerfilRepositorio prestadores;

    public ClientePublicoService(UsuarioRepositorio usuarios, ContratacaoRepositorio contratacoes,
            ContratacaoHistoricoRepositorio historico, AvaliacaoService avaliacoes,
            PrestadorPerfilRepositorio prestadores) {
        this.usuarios = usuarios;
        this.contratacoes = contratacoes;
        this.historico = historico;
        this.avaliacoes = avaliacoes;
        this.prestadores = prestadores;
    }

    @Transactional(readOnly = true)
    public ClientePerfilResposta perfil(Long usuarioId, Usuario logado) {
        Usuario u = buscar(usuarioId);
        var resumo = avaliacoes.resumosPorUsuario(TipoAvaliacao.PRESTADOR_AVALIA_CLIENTE).get(usuarioId);
        NivelProfissional.Detalhe detalhe = nivel(usuarioId);
        boolean proprio = logado != null && logado.getId().equals(usuarioId);
        String nome = proprio ? u.getNome() : AvaliacaoResposta.abreviar(u.getNome());
        return new ClientePerfilResposta(u.getId(), nome, u.getFotoUrl(), u.getCidade(), u.getUf(), u.getCriadoEm(),
                detalhe.indicadores().concluidas(), detalhe.indicadores().canceladasPeloPrestador(),
                resumo == null ? null : resumo.notaMedia(), resumo == null ? 0 : resumo.total(),
                detalhe.atual().numero(), detalhe.atual().nome(),
                prestadores.findByUsuarioIdAndAtivoTrue(usuarioId).isPresent());
    }

    @Transactional(readOnly = true)
    public AvaliacoesDoPrestadorResposta avaliacoes(Long usuarioId) {
        buscar(usuarioId);
        return avaliacoes.doCliente(usuarioId);
    }

    @Transactional(readOnly = true)
    public NivelProfissional.Detalhe nivel(Long usuarioId) {
        buscar(usuarioId);
        long concluidas = contratacoes.countByClienteIdAndStatus(usuarioId, StatusContratacao.CONCLUIDA);
        long canceladas = historico.cancelamentosComoCliente(usuarioId, StatusContratacao.CANCELADA);
        ResumoAvaliacoes resumo = avaliacoes.resumosPorUsuario(TipoAvaliacao.PRESTADOR_AVALIA_CLIENTE).get(usuarioId);
        return NivelProfissional.detalhar(new NivelProfissional.Indicadores(concluidas, canceladas,
                resumo == null ? 0 : resumo.total(),
                resumo == null || resumo.notaMedia() == null ? 0 : resumo.notaMedia().doubleValue()));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).filter(u -> u.getStatus() == StatusUsuario.ATIVO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "usuário não encontrado"));
    }
}
