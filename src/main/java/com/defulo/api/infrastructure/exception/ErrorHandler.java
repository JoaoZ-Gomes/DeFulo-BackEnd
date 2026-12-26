package com.defulo.api.infrastructure.exception;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Transforma exceções em respostas HTTP com o mesmo formato em toda a API:
 * {@code timestamp}, {@code status}, {@code erro} e {@code mensagem}
 * ({@code campos} no lugar da mensagem em erros de validação).
 */
@Slf4j
@RestControllerAdvice
public class ErrorHandler {

    // ─── Requisição inválida (400) ───────────────────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacao(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getAllErrors().forEach(erro -> campos.put(
                erro instanceof FieldError campo ? campo.getField() : erro.getObjectName(),
                erro.getDefaultMessage()));
        return validacao(campos);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, Object>> validacaoDeParametros(HandlerMethodValidationException ex) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(resultado -> {
            String parametro = resultado.getMethodParameter().getParameterName();
            String item = resultado.getContainerIndex() == null
                    ? parametro : parametro + "[" + resultado.getContainerIndex() + "]";
            for (MessageSourceResolvable erro : resultado.getResolvableErrors()) {
                String campo = erro instanceof FieldError f ? item + "." + f.getField() : item;
                campos.put(campo, erro.getDefaultMessage());
            }
        });
        return validacao(campos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> corpoIlegivel(HttpMessageNotReadableException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "O corpo da requisição está ausente ou tem um valor em formato inválido.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> tipoInvalido(MethodArgumentTypeMismatchException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "Valor inválido para o parâmetro '" + ex.getName() + "'.");
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<Map<String, Object>> ordenacaoInvalida(PropertyReferenceException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "Não é possível ordenar por '" + ex.getPropertyName() + "'.");
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<Map<String, Object>> regraDeNegocio(RegraDeNegocioException ex) {
        return resposta(HttpStatus.BAD_REQUEST, "Regra de negócio violada", ex.getMessage());
    }

    // ─── Autenticação e permissão (401, 403, 429) ────────────────────────────

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> autenticacao(AuthenticationException ex) {
        String mensagem = "Faça login para acessar este recurso.";
        if (ex instanceof BadCredentialsException) {
            mensagem = "Email ou senha incorretos.";
        } else if (ex instanceof DisabledException) {
            mensagem = "Cadastro aguardando aprovação de um administrador.";
        }
        return resposta(HttpStatus.UNAUTHORIZED, "Falha na autenticação", mensagem);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<Map<String, Object>> tokenInvalido(InvalidTokenException ex) {
        return resposta(HttpStatus.UNAUTHORIZED, "Token inválido ou expirado", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> acessoNegado(AccessDeniedException ex) {
        return resposta(HttpStatus.FORBIDDEN, "Acesso negado", ex.getMessage());
    }

    @ExceptionHandler(MuitasTentativasException.class)
    public ResponseEntity<Map<String, Object>> muitasTentativas(MuitasTentativasException ex) {
        return resposta(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas", ex.getMessage());
    }

    // ─── Recursos (404, 409) ─────────────────────────────────────────────────

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> naoEncontrado(RecursoNaoEncontradoException ex) {
        return resposta(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridade(DataIntegrityViolationException ex) {
        return resposta(HttpStatus.CONFLICT, "Violação de integridade de dados", mensagemDeIntegridade(ex));
    }

    /** Traduz a constraint violada para uma mensagem que o usuário entende. */
    public static String mensagemDeIntegridade(DataIntegrityViolationException ex) {
        String causa = ex.getRootCause() != null ? String.valueOf(ex.getRootCause().getMessage()) : "";
        if (causa.contains("fk_fazenda_produtor")) {
            return "Não é possível excluir: este produtor ainda possui fazendas cadastradas.";
        }
        if (causa.contains("fk_talhao_fazenda")) {
            return "Não é possível excluir: esta fazenda ainda possui talhões cadastrados.";
        }
        if (causa.contains("fk_evento_talhao")) {
            return "Não é possível excluir: este talhão ainda possui eventos de manejo registrados.";
        }
        if (causa.contains("fk_inspecao_")) {
            return "Não é possível excluir: existem inspeções de campo vinculadas a este registro.";
        }
        if (causa.contains("uq_talhao_numero_fazenda")) {
            return "Já existe um talhão com este número nesta fazenda.";
        }
        if (causa.contains("usuarios_email_key")) {
            return "Este e-mail já está em uso.";
        }
        if (causa.contains("usuarios_cpf_key")) {
            return "Este CPF já está cadastrado.";
        }
        return "Operação violou uma restrição do banco de dados.";
    }

    // ─── Demais erros ────────────────────────────────────────────────────────

    /** Erros do próprio Spring mantêm o status; qualquer outro vira 500 sem expor detalhes. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> demais(Exception ex) {
        if (ex instanceof ErrorResponse erro) {
            HttpStatusCode status = erro.getStatusCode();
            return status.value() == HttpStatus.NOT_FOUND.value()
                    ? resposta(status, "Recurso não encontrado", "Rota não encontrada.")
                    : resposta(status, "Requisição inválida", erro.getBody().getDetail());
        }
        log.error("Erro inesperado", ex);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Ocorreu um erro inesperado. Tente novamente mais tarde.");
    }

    private static ResponseEntity<Map<String, Object>> validacao(Map<String, String> campos) {
        Map<String, Object> corpo = corpo(HttpStatus.BAD_REQUEST, "Erro de validação");
        corpo.put("campos", campos);
        return ResponseEntity.badRequest().body(corpo);
    }

    private static ResponseEntity<Map<String, Object>> resposta(HttpStatusCode status, String erro, String mensagem) {
        Map<String, Object> corpo = corpo(status, erro);
        corpo.put("mensagem", mensagem);
        return ResponseEntity.status(status).body(corpo);
    }

    private static Map<String, Object> corpo(HttpStatusCode status, String erro) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("timestamp", LocalDateTime.now());
        corpo.put("status", status.value());
        corpo.put("erro", erro);
        return corpo;
    }
}
