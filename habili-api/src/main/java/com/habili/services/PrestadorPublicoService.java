package com.habili.services;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.PrestadorPerfil;
import com.habili.entidades.Servico;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.StatusContratacao;
import com.habili.entidades.enums.StatusServico;
import com.habili.entidades.enums.StatusUsuario;
import com.habili.recursos.PrestadorPublicoRecurso.PrestadorPublicoResposta;
import com.habili.repositorios.ContratacaoRepositorio;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.ServicoRepositorio;

// monta o perfil público dos prestadores a partir dos serviços ativos e das contratações concluídas
@Service
public class PrestadorPublicoService {

    private final PrestadorPerfilRepositorio prestadores;
    private final ServicoRepositorio servicos;
    private final ContratacaoRepositorio contratacoes;

    public PrestadorPublicoService(PrestadorPerfilRepositorio prestadores, ServicoRepositorio servicos,
            ContratacaoRepositorio contratacoes) {
        this.prestadores = prestadores;
        this.servicos = servicos;
        this.contratacoes = contratacoes;
    }

    // só prestadores com pelo menos um serviço ativo aparecem na vitrine
    @Transactional(readOnly = true)
    public List<PrestadorPublicoResposta> listar() {
        Map<Long, List<Servico>> porPrestador = new HashMap<>();
        for (Servico s : servicos.filtrar(StatusServico.ATIVO, null, null)) {
            porPrestador.computeIfAbsent(s.getPrestador().getId(), k -> new java.util.ArrayList<>()).add(s);
        }
        Map<Long, Long> concluidas = concluidasPorPrestador();
        return porPrestador.values().stream()
                .filter(lista -> visivel(lista.get(0).getPrestador()))
                .map(lista -> montar(lista.get(0).getPrestador(), lista,
                        concluidas.getOrDefault(lista.get(0).getPrestador().getId(), 0L)))
                .sorted(Comparator.comparing(PrestadorPublicoResposta::verificado).reversed()
                        .thenComparing(PrestadorPublicoResposta::servicosConcluidos, Comparator.reverseOrder())
                        .thenComparing(PrestadorPublicoResposta::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Transactional(readOnly = true)
    public PrestadorPublicoResposta buscar(Long id) {
        PrestadorPerfil p = prestadores.findByIdAndAtivoTrue(id).filter(this::visivel)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "profissional não encontrado"));
        List<Servico> ativos = servicos.findByPrestadorIdOrderById(p.getId()).stream()
                .filter(s -> s.getStatus() == StatusServico.ATIVO).toList();
        return montar(p, ativos, concluidasPorPrestador().getOrDefault(p.getId(), 0L));
    }

    private boolean visivel(PrestadorPerfil p) {
        return p.isAtivo() && p.getUsuario().getStatus() == StatusUsuario.ATIVO;
    }

    private Map<Long, Long> concluidasPorPrestador() {
        Map<Long, Long> mapa = new HashMap<>();
        contratacoes.totaisPorPrestador(StatusContratacao.CONCLUIDA)
                .forEach(t -> mapa.put(t.getPrestadorId(), t.getTotal()));
        return mapa;
    }

    private PrestadorPublicoResposta montar(PrestadorPerfil p, List<Servico> ativos, long concluidas) {
        Usuario u = p.getUsuario();
        Servico maisBarato = ativos.stream().min(Comparator.comparing(Servico::getPreco)).orElse(null);
        List<String> categorias = ativos.stream().map(s -> s.getCategoria().getNome()).distinct().sorted().toList();
        return new PrestadorPublicoResposta(p.getId(), u.getId(), u.getNome(), u.getCidade(), u.getUf(),
                p.getBiografia(), p.getRaioAtendimentoKm(), p.isAgendaCheia(), p.isVerificado(), categorias,
                maisBarato == null ? null : maisBarato.getPreco(),
                maisBarato == null ? null : maisBarato.getTipoCobranca(),
                ativos.size(), concluidas, p.getCriadoEm());
    }
}
