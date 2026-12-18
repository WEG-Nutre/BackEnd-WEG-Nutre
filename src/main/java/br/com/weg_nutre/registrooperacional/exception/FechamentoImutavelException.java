package br.com.weg_nutre.registrooperacional.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class FechamentoImutavelException extends RegraDeNegocioException {

	public FechamentoImutavelException() {
		super("Não é possível alterar um fechamento confirmado.");
	}
}
