package com.habili.services;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.habili.entidades.Categoria;
import com.habili.entidades.enums.StatusSubcategoria;
import com.habili.excecoes.RegraNegocioException;
import com.habili.recursos.CategoriaResposta;
import com.habili.recursos.SubcategoriaResposta;
import com.habili.repositorios.CategoriaRepositorio;
import com.habili.repositorios.ServicoRepositorio;
import com.habili.repositorios.SubcategoriaRepositorio;
import com.habili.entidades.enums.StatusServico;

@Service
public class CategoriaService {
    private final CategoriaRepositorio categorias;
    private final SubcategoriaRepositorio subcategorias;
    private final ServicoRepositorio servicos;
    public CategoriaService(CategoriaRepositorio categorias, SubcategoriaRepositorio subcategorias, ServicoRepositorio servicos) {
        this.categorias = categorias; this.subcategorias = subcategorias; this.servicos = servicos;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResposta> listar() {
        Map<Long, List<SubcategoriaResposta>> porCategoria = subcategorias
                .findByStatusOrderById(StatusSubcategoria.ATIVA).stream().map(SubcategoriaResposta::de)
                .collect(Collectors.groupingBy(SubcategoriaResposta::categoriaId));
        return categorias.findByAtivaTrueOrderById().stream()
                .map(c -> CategoriaResposta.de(c, porCategoria.getOrDefault(c.getId(), List.of()))).toList();
    }
    @Transactional(readOnly = true)
    public CategoriaResposta buscar(Long id) { return resposta(buscarEntidade(id)); }
    @Transactional
    public CategoriaResposta cadastrar(Categoria categoria) {
        if (categorias.existsByNomeIgnoreCase(categoria.getNome()))
            throw new RegraNegocioException("já existe uma categoria com esse nome");
        categoria.setId(null); categoria.setAtiva(true);
        return resposta(categorias.save(categoria));
    }
    @Transactional
    public CategoriaResposta atualizar(Long id, Categoria dados) {
        Categoria categoria = buscarEntidade(id);
        if (categorias.existsByNomeIgnoreCaseAndIdNot(dados.getNome(), id))
            throw new RegraNegocioException("já existe uma categoria com esse nome");
        categoria.setNome(dados.getNome()); categoria.setDescricao(dados.getDescricao());
        return resposta(categorias.save(categoria));
    }
    @Transactional
    public void excluir(Long id) {
        Categoria categoria = buscarEntidade(id);
        // regra de negócio: não exclui categoria que ainda tem serviços ativos
        if (servicos.existsByCategoriaIdAndStatus(id, StatusServico.ATIVO))
            throw new RegraNegocioException("não é possível excluir a categoria: existem serviços ativos associados a ela");
        categoria.setAtiva(false); categorias.save(categoria);
    }
    private Categoria buscarEntidade(Long id) {
        return categorias.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "categoria não encontrada"));
    }
    private CategoriaResposta resposta(Categoria categoria) {
        return CategoriaResposta.de(categoria, subcategorias.findByCategoriaIdAndStatusOrderById(categoria.getId(), StatusSubcategoria.ATIVA)
                .stream().map(SubcategoriaResposta::de).toList());
    }
}
