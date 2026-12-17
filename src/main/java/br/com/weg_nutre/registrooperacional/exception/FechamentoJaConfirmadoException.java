package br.com.weg_nutre.registrooperacional.exception;

import br.com.weg_nutre.shared.exception.ConflitoException;

public final class FechamentoJaConfirmadoException extends ConflitoException {

	public FechamentoJaConfirmadoException() {
		super("Já existe um fechamento confirmado para este cardápio.");
	}
}
