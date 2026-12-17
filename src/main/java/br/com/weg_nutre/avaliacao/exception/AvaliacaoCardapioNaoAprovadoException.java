package br.com.weg_nutre.avaliacao.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class AvaliacaoCardapioNaoAprovadoException extends RegraDeNegocioException {

	public AvaliacaoCardapioNaoAprovadoException() {
		super("Somente cardápios aprovados podem ser avaliados.");
	}
}
