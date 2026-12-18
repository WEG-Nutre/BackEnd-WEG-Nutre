package br.com.weg_nutre.prato.dto.response;

import br.com.weg_nutre.ingrediente.enums.Alergeno;
import br.com.weg_nutre.prato.enums.CategoriaPrato;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record PratoDetalheResponse(
		Long id,
		String nome,
		String descricao,
		BigDecimal porcaoGramas,
		BigDecimal calorias,
		BigDecimal proteinas,
		BigDecimal gorduras,
		BigDecimal carboidratos,
		boolean contemAcucar,
		String modoDePreparo,
		String fotoUrl,
		CategoriaPrato categoria,
		List<IngredientePratoResponse> ingredientes,
		Set<Alergeno> alergenos,
		BigDecimal custoPorPorcao) {}
