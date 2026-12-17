package br.com.weg_nutre.shared.exception;

import br.com.weg_nutre.shared.dto.response.ErroResponse;
import br.com.weg_nutre.shared.validation.ErrosValidacao;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String NAO_ENCONTRADO = "Recurso não encontrado";
	private static final String CONFLITO = "Conflito";
	private static final String REGRA_DE_NEGOCIO = "Violação de regra de negócio";

	@ExceptionHandler
	public ResponseEntity<ErroResponse> tratarRecursoNaoEncontrado(
			RecursoNaoEncontradoException ex) {
		return resposta(404, NAO_ENCONTRADO, ex.getMessage());
	}

	@ExceptionHandler
	public ResponseEntity<ErroResponse> tratarConflito(ConflitoException ex) {
		return resposta(409, CONFLITO, ex.getMessage());
	}

	@ExceptionHandler
	public ResponseEntity<ErroResponse> tratarRegraDeNegocio(RegraDeNegocioException ex) {
		return resposta(422, REGRA_DE_NEGOCIO, ex.getMessage());
	}

	@ExceptionHandler
	public ResponseEntity<ErroResponse> tratarErroInesperado(Exception ex) {
		return ResponseEntity.internalServerError().body(erroInterno(ex, 500));
	}

	private ResponseEntity<ErroResponse> resposta(int status, String erro, String mensagem) {
		return ResponseEntity.status(status).body(new ErroResponse(status, erro, mensagem));
	}

	@Override
	protected ResponseEntity<Object> handleExceptionInternal(
			Exception ex,
			Object body,
			HttpHeaders headers,
			HttpStatusCode status,
			WebRequest request) {
		ErroResponse erro = tratarErroHttp(ex, status.value());
		return super.handleExceptionInternal(ex, erro, headers, status, request);
	}

	private ErroResponse tratarErroHttp(Exception ex, int status) {
		if (status >= 500) {
			return erroInterno(ex, status);
		}
		return switch (status) {
			case 400 ->
					new ErroResponse(
							status,
							"Dados inválidos",
							"Verifique os dados informados.",
							ErrosValidacao.extrair(ex));
			case 401 ->
					new ErroResponse(status, "Não autenticado", "Autentique-se para continuar.");
			case 403 ->
					new ErroResponse(
							status, "Acesso negado", "Seu perfil não permite esta operação.");
			case 404 ->
					new ErroResponse(
							status, NAO_ENCONTRADO, "O recurso solicitado não foi encontrado.");
			case 409 ->
					new ErroResponse(
							status, CONFLITO, "A operação conflita com o estado atual do recurso.");
			case 422 ->
					new ErroResponse(
							status, REGRA_DE_NEGOCIO, "A operação viola uma regra de negócio.");
			default ->
					new ErroResponse(
							status, "Erro na requisição", "Não foi possível atender à requisição.");
		};
	}

	private ErroResponse erroInterno(Exception ex, int status) {
		logger.error("Erro inesperado ao processar a requisição", ex);
		return new ErroResponse(status, "Erro interno", "Ocorreu um erro inesperado.");
	}
}
