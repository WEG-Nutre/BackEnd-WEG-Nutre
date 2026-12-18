package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.ConflitoException;

public final class CardapioJaExistenteException extends ConflitoException {

	public CardapioJaExistenteException() {
		super("Já existe um cardápio para esta data.");
	}
}
