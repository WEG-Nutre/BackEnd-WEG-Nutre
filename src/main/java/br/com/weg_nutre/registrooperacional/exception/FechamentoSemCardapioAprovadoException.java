package br.com.weg_nutre.registrooperacional.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class FechamentoSemCardapioAprovadoException extends RegraDeNegocioException {

	public FechamentoSemCardapioAprovadoException() {
		super("O fechamento exige um cardápio aprovado.");
	}
}
