package com.mecaniqa.api.exception;

/** Falha ao acessar o banco de dados: respondida com HTTP 500 e mensagem clara. */
public class ErroAcessoDadosException extends RuntimeException {
    public ErroAcessoDadosException(String mensagem) {
        super(mensagem);
    }

    public ErroAcessoDadosException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
