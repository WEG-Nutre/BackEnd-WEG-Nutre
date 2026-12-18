package br.com.weg_nutre.avaliacao.exception;

import br.com.weg_nutre.shared.exception.ConflitoException;

public final class AvaliacaoJaEnviadaException extends ConflitoException {

	public AvaliacaoJaEnviadaException() {
		super("Você já avaliou este cardápio.");
	}
}
