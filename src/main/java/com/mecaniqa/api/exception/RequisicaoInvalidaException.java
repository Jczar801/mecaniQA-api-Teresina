package com.mecaniqa.api.exception;

/** Dados de entrada inválidos (regra de negócio): respondida com HTTP 400. */
public class RequisicaoInvalidaException extends RuntimeException {
    public RequisicaoInvalidaException(String mensagem) {
        super(mensagem);
    }
}
