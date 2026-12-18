package br.com.weg_nutre.prato.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class UnidadesIncompativeisException extends RegraDeNegocioException {

	public UnidadesIncompativeisException() {
		super(
				"A unidade usada na receita é incompatível com a unidade de referência do ingrediente.");
	}
}
