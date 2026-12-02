package com.mecaniqa.api.exception;

import com.mecaniqa.api.dto.ErroRespostaDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Tratamento global de exceções (OAT 4): substitui os blocos try/catch que existiam
 * em cada Controller na OAT 3. Toda resposta de erro usa o mesmo payload {@link ErroRespostaDTO}.
 *
 * Herdar de ResponseEntityExceptionHandler garante que os erros padrão do Spring MVC
 * (JSON malformado, corpo ausente, método não suportado, rota inexistente...) mantêm
 * o status HTTP correto e também passam a usar o payload padronizado.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroRespostaDTO> tratarNaoEncontrado(RecursoNaoEncontradoException e, WebRequest request) {
        return resposta(HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ErroRespostaDTO> tratarRequisicaoInvalida(RequisicaoInvalidaException e, WebRequest request) {
        return resposta(HttpStatus.BAD_REQUEST, e.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroRespostaDTO> tratarParametroInvalido(MethodArgumentTypeMismatchException e, WebRequest request) {
        return resposta(HttpStatus.BAD_REQUEST, "Valor inválido para o parâmetro '" + e.getName() + "'", request);
    }

    /** Ex.: excluir uma peça ou serviço que ainda está vinculado a um pedido ou ordem de serviço. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroRespostaDTO> tratarConflito(DataIntegrityViolationException e, WebRequest request) {
        return resposta(HttpStatus.CONFLICT,
                "A operação viola a integridade dos dados: o registro pode estar vinculado a outro recurso.", request);
    }

    @ExceptionHandler({ErroAcessoDadosException.class, DataAccessException.class, CannotCreateTransactionException.class})
    public ResponseEntity<ErroRespostaDTO> tratarErroBanco(Exception e, WebRequest request) {
        log.error("Erro de acesso ao banco de dados", e);
        String mensagem = e instanceof ErroAcessoDadosException ? e.getMessage()
                : "Não foi possível acessar o banco de dados. Verifique se o MySQL está no ar e se a URL, "
                        + "o usuário e a senha configurados em application.properties estão corretos.";
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, mensagem, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroRespostaDTO> tratarErroInesperado(Exception e, WebRequest request) {
        log.error("Erro inesperado", e);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno inesperado.", request);
    }

    /** Padroniza o corpo das exceções do Spring MVC tratadas pela classe base. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        String mensagem = e instanceof HttpMessageNotReadableException
                ? "Corpo da requisição inválido ou ausente." : e.getMessage();
        ErroRespostaDTO erro = new ErroRespostaDTO(statusCode.value(),
                status != null ? status.getReasonPhrase() : String.valueOf(statusCode.value()), mensagem, caminho(request));
        return ResponseEntity.status(statusCode).headers(headers).body(erro);
    }

    private ResponseEntity<ErroRespostaDTO> resposta(HttpStatus status, String mensagem, WebRequest request) {
        return ResponseEntity.status(status)
                .body(new ErroRespostaDTO(status.value(), status.getReasonPhrase(), mensagem, caminho(request)));
    }

    private String caminho(WebRequest request) {
        return request instanceof ServletWebRequest servlet ? servlet.getRequest().getRequestURI() : null;
    }
}
