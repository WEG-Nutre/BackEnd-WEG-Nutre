package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class CardapioEmFimDeSemanaException extends RegraDeNegocioException {

	public CardapioEmFimDeSemanaException() {
		super("Não é possível criar cardápios aos sábados ou domingos.");
	}
}
