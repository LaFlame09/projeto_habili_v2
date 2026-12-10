package com.habili.services;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.PrestadorPerfil;
import com.habili.entidades.Servico;
import com.habili.entidades.Subcategoria;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.Perfil;
import com.habili.entidades.enums.StatusServico;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.ServicoRequisicao;
import com.habili.recursos.ServicoResposta;
import com.habili.repositorios.PrestadorPerfilRepositorio;
import com.habili.repositorios.ServicoRepositorio;

@Service
public class ServicoService {
    private final ServicoRepositorio servicos;
    private final PrestadorPerfilRepositorio prestadores;
    private final CriadorSubcategoria criadorSubcategoria;
    private final ArmazenamentoService armazenamento;
    public ServicoService(ServicoRepositorio servicos, PrestadorPerfilRepositorio prestadores, CriadorSubcategoria criadorSubcategoria,
            ArmazenamentoService armazenamento) {
        this.servicos=servicos; this.prestadores=prestadores; this.criadorSubcategoria=criadorSubcategoria; this.armazenamento=armazenamento;
    }
    @Transactional(readOnly=true)
    public List<ServicoResposta> listar(Long categoriaId, Long subcategoriaId) {
        return servicos.filtrar(StatusServico.ATIVO,categoriaId,subcategoriaId).stream().map(ServicoResposta::de).toList();
    }
    @Transactional(readOnly=true)
    public List<ServicoResposta> meus(Usuario logado) {
        PrestadorPerfil p=prestadorDo(logado);
        return servicos.findByPrestadorIdOrderById(p.getId()).stream().map(ServicoResposta::de).toList();
    }
    @Transactional(readOnly=true)
    public ServicoResposta buscar(Long id) {
        return servicos.findById(id).filter(s->s.getStatus()==StatusServico.ATIVO).map(ServicoResposta::de)
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"serviço não encontrado"));
    }
    @Transactional
    public ServicoResposta cadastrar(ServicoRequisicao dados, Usuario logado) {
        PrestadorPerfil prestador=travar(prestadorDo(logado));
        Subcategoria sub=criadorSubcategoria.paraServico(dados.subcategoriaId(),dados.categoriaId(),dados.novaSubcategoria(),logado);
        exigirSubcategoriaLivre(prestador,sub,null);
        Servico s=new Servico(); s.setPrestador(prestador); dados.aplicar(s,sub);
        return ServicoResposta.de(servicos.save(s));
    }
    @Transactional
    public ServicoResposta atualizar(Long id, ServicoRequisicao dados, Usuario logado) {
        Servico s=buscarDoDonoOuAdmin(id,logado);
        if(s.getStatus()==StatusServico.INATIVO) throw new RegraNegocioException("serviço inativo não pode ser editado");
        PrestadorPerfil p=travar(s.getPrestador());
        Subcategoria sub=criadorSubcategoria.paraServico(dados.subcategoriaId(),dados.categoriaId(),dados.novaSubcategoria(),logado);
        if(s.getStatus()==StatusServico.ATIVO) exigirSubcategoriaLivre(p,sub,id);
        dados.aplicar(s,sub); return ServicoResposta.de(servicos.save(s));
    }
    @Transactional
    public void excluir(Long id, Usuario logado) {
        Servico s=buscarDoDonoOuAdmin(id,logado); s.setStatus(StatusServico.INATIVO); servicos.save(s);
    }
    // imagem principal do serviço: só o dono (ou ADMIN); a antiga é apagada depois de salvar a nova
    @Transactional
    public ServicoResposta trocarImagem(Long id, MultipartFile arquivo, Usuario logado) {
        Servico s=buscarDoDonoOuAdmin(id,logado);
        if(s.getStatus()==StatusServico.INATIVO) throw new RegraNegocioException("serviço inativo não pode ser editado");
        String novo=armazenamento.salvarImagem(arquivo);
        String antigo=s.getImagem();
        s.setImagem(novo);
        ServicoResposta resposta=ServicoResposta.de(servicos.save(s));
        armazenamento.excluir(antigo);
        return resposta;
    }
    @Transactional
    public ServicoResposta removerImagem(Long id, Usuario logado) {
        Servico s=buscarDoDonoOuAdmin(id,logado);
        String antigo=s.getImagem();
        s.setImagem(null);
        ServicoResposta resposta=ServicoResposta.de(servicos.save(s));
        armazenamento.excluir(antigo);
        return resposta;
    }
    private PrestadorPerfil prestadorDo(Usuario logado) {
        return prestadores.findByUsuarioIdAndAtivoTrue(logado.getId()).orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,
                "só prestador pode fazer isso; cadastre o primeiro serviço em POST /usuarios/{id}/prestador"));
    }
    private PrestadorPerfil travar(PrestadorPerfil p) { return prestadores.travar(p.getId()).orElseThrow(); }
    private Servico buscarDoDonoOuAdmin(Long id, Usuario logado) {
        Servico s=servicos.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"serviço não encontrado"));
        boolean dono=s.getPrestador().getUsuario().getId().equals(logado.getId());
        if(!dono && logado.getPerfil()!=Perfil.ADMIN) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"só o dono do serviço ou um ADMIN pode fazer isso");
        return s;
    }
    private void exigirSubcategoriaLivre(PrestadorPerfil p, Subcategoria sub, Long ignorado) {
        if(servicos.existeNaSubcategoria(p.getId(),sub.getId(),StatusServico.ATIVO,ignorado))
            throw new RegraNegocioException("você já tem um serviço ativo na subcategoria " + sub.getNome() + "; edite o serviço existente");
    }
}
