package br.com.weg_nutre.shared.dto.response;

import java.util.Map;

public record ErroResponse(int status, String erro, String mensagem, Map<String, String> campos) {

	public ErroResponse(int status, String erro, String mensagem) {
		this(status, erro, mensagem, Map.of());
	}
}
