package com.habili.entidades.enums;

// quem avalia quem numa contratação concluída
public enum TipoAvaliacao {
    CLIENTE_AVALIA_PRESTADOR,
    PRESTADOR_AVALIA_CLIENTE;

    public TipoAvaliacao oposto() {
        return this == CLIENTE_AVALIA_PRESTADOR ? PRESTADOR_AVALIA_CLIENTE : CLIENTE_AVALIA_PRESTADOR;
    }
}
