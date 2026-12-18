package br.com.weg_nutre.prato.dto.response;

import br.com.weg_nutre.ingrediente.enums.Alergeno;
import br.com.weg_nutre.ingrediente.enums.UnidadeMedida;
import java.math.BigDecimal;
import java.util.Set;

public record IngredientePratoResponse(
		Long id,
		String nome,
		BigDecimal quantidadePorPorcao,
		UnidadeMedida unidadeUsada,
		BigDecimal custoPorPorcao,
		Set<Alergeno> alergenos) {}
