package br.com.weg_nutre.prato.dto.response;

import br.com.weg_nutre.prato.enums.CategoriaPrato;
import java.math.BigDecimal;

public record PratoListagemResponse(
		Long id, String nome, CategoriaPrato categoria, BigDecimal porcaoGramas) {}
