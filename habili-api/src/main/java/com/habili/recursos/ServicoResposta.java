package com.habili.recursos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.habili.entidades.Categoria;
import com.habili.entidades.PrestadorPerfil;
import com.habili.entidades.Servico;
import com.habili.entidades.Subcategoria;
import com.habili.entidades.Usuario;
import com.habili.entidades.enums.StatusServico;
import com.habili.entidades.enums.TipoCobranca;

// dados do serviço devolvidos no JSON
public record ServicoResposta(
        Long id,
        String titulo,
        String descricao,
        BigDecimal preco,
        TipoCobranca tipoCobranca,
        StatusServico status,
        Resumo categoria,
        Resumo subcategoria,
        PrestadorResumo prestador,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm,
        String imagemUrl) {

    public record Resumo(Long id, String nome) {
    }

    public record PrestadorResumo(Long id, Long usuarioId, String nome, String cidade, String uf, boolean verificado,
            String fotoUrl) {
    }

    public static ServicoResposta de(Servico servico) {
        Categoria categoria = servico.getCategoria();
        Subcategoria subcategoria = servico.getSubcategoria();
        PrestadorPerfil prestador = servico.getPrestador();
        Usuario usuario = prestador.getUsuario();
        return new ServicoResposta(
                servico.getId(),
                servico.getTitulo(),
                servico.getDescricao(),
                servico.getPreco(),
                servico.getTipoCobranca(),
                servico.getStatus(),
                new Resumo(categoria.getId(), categoria.getNome()),
                new Resumo(subcategoria.getId(), subcategoria.getNome()),
                new PrestadorResumo(prestador.getId(), usuario.getId(), usuario.getNome(),
                        usuario.getCidade(), usuario.getUf(), prestador.isVerificado(), usuario.getFotoUrl()),
                servico.getCriadoEm(),
                servico.getAtualizadoEm(),
                com.habili.services.ArmazenamentoService.url(servico.getImagem()));
    }
}
