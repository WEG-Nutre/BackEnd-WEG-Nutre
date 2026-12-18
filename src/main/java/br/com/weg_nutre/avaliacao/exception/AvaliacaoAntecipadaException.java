package br.com.weg_nutre.avaliacao.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class AvaliacaoAntecipadaException extends RegraDeNegocioException {

	public AvaliacaoAntecipadaException() {
		super("A avaliação só fica disponível a partir da data da refeição.");
	}
}
