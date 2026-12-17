package br.com.weg_nutre.shared.exception;

public class RecursoNaoEncontradoException extends RuntimeException {

	public RecursoNaoEncontradoException(String mensagem) {
		super(mensagem);
	}

	public RecursoNaoEncontradoException(String recurso, Long id) {
		this(recurso + " com ID " + id + " não encontrado.");
	}
}
