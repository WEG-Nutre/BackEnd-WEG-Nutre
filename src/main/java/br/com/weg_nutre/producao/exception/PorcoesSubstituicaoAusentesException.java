package br.com.weg_nutre.producao.exception;

import br.com.weg_nutre.shared.exception.RegraDeNegocioException;

public final class PorcoesSubstituicaoAusentesException extends RegraDeNegocioException {

	public PorcoesSubstituicaoAusentesException() {
		super("Informe as porções do novo preparo ao substituir o prato.");
	}
}
