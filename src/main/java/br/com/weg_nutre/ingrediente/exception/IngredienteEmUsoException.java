package br.com.weg_nutre.ingrediente.exception;

import br.com.weg_nutre.shared.exception.ConflitoException;

public final class IngredienteEmUsoException extends ConflitoException {

	public IngredienteEmUsoException() {
		super("Não é possível excluir um ingrediente usado em uma receita.");
	}
}
