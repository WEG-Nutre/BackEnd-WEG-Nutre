package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class CardapioAprovadoException extends RegraDeNegocioException {

	public CardapioAprovadoException() {
		super(
				"Não é possível alterar a composição, os custos ou a produção de um cardápio aprovado.");
	}
}
