package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;
import java.util.List;

public final class CardapioIncompletoException extends RegraDeNegocioException {

	public CardapioIncompletoException() {
		super("Preencha as posições obrigatórias do cardápio.");
	}

	public CardapioIncompletoException(List<String> posicoesFaltantes) {
		super(
				"Preencha as posições obrigatórias do cardápio: "
						+ String.join(", ", posicoesFaltantes)
						+ ".");
	}
}
