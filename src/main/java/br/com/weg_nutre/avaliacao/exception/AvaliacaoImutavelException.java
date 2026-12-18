package br.com.weg_nutre.avaliacao.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class AvaliacaoImutavelException extends RegraDeNegocioException {

	public AvaliacaoImutavelException() {
		super("Não é possível alterar ou excluir uma avaliação enviada.");
	}
}
