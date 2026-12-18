package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class CategoriaIncompativelComPosicaoException extends RegraDeNegocioException {

	public CategoriaIncompativelComPosicaoException() {
		super("A categoria do prato não corresponde à posição do cardápio.");
	}
}
