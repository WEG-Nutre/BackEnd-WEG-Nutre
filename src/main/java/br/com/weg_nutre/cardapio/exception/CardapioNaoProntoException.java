package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class CardapioNaoProntoException extends RegraDeNegocioException {

	public CardapioNaoProntoException() {
		super("O cardápio precisa estar pronto para aprovação.");
	}
}
