package com.habili.excecoes;

/** Exceção lançada quando uma operação viola uma regra do domínio Habili. */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
