package com.habili.services;

/** Tipos de imagem aceitos, reconhecidos pelo conteúdo do arquivo (não pelo nome nem pelo Content-Type enviado). */
public enum TipoImagem {
    JPEG("jpg", "image/jpeg"), PNG("png", "image/png"), WEBP("webp", "image/webp");

    private final String extensao;
    private final String mime;

    TipoImagem(String extensao, String mime) {
        this.extensao = extensao;
        this.mime = mime;
    }

    public String extensao() {
        return extensao;
    }

    public String mime() {
        return mime;
    }

    /** Devolve o tipo pelos primeiros bytes, ou null se não for uma imagem aceita. */
    public static TipoImagem detectar(byte[] b) {
        if (b == null) {
            return null;
        }
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return JPEG;
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G' && b[4] == 0x0D
                && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return PNG;
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E'
                && b[10] == 'B' && b[11] == 'P') {
            return WEBP;
        }
        return null;
    }

    /** Tipo pela extensão do nome já salvo (para servir o arquivo). */
    public static TipoImagem daExtensao(String nome) {
        for (TipoImagem t : values()) {
            if (nome.endsWith("." + t.extensao)) {
                return t;
            }
        }
        return null;
    }
}
