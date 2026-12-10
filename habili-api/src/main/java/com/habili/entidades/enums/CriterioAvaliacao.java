package com.habili.entidades.enums;

import java.util.List;

// critérios de nota (1 a 5) de cada tipo de avaliação
public enum CriterioAvaliacao {
    QUALIDADE,
    PONTUALIDADE,
    COMUNICACAO,
    ORGANIZACAO,
    CUSTO_BENEFICIO,
    RESPEITO,
    CUMPRIMENTO_COMBINADOS,
    COLABORACAO;

    private static final List<CriterioAvaliacao> DO_CLIENTE = List.of(QUALIDADE, PONTUALIDADE, COMUNICACAO,
            ORGANIZACAO, CUSTO_BENEFICIO);
    private static final List<CriterioAvaliacao> DO_PRESTADOR = List.of(COMUNICACAO, RESPEITO,
            CUMPRIMENTO_COMBINADOS, PONTUALIDADE, COLABORACAO);

    // critérios exigidos em cada tipo de avaliação
    public static List<CriterioAvaliacao> de(TipoAvaliacao tipo) {
        return tipo == TipoAvaliacao.CLIENTE_AVALIA_PRESTADOR ? DO_CLIENTE : DO_PRESTADOR;
    }
}
