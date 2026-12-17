package br.com.weg_nutre.cardapio.exception;

import br.com.weg_nutre.shared.exception.ConflitoException;

public final class RevisaoCardapioDesatualizadaException extends ConflitoException {

	public RevisaoCardapioDesatualizadaException() {
		super("O cardápio mudou desde a última revisão. Revise a versão atual antes de aprovar.");
	}
}
