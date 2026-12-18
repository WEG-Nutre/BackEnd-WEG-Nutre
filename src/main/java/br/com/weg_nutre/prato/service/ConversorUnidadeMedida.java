package br.com.weg_nutre.prato.service;

import br.com.weg_nutre.ingrediente.enums.UnidadeMedida;
import br.com.weg_nutre.prato.exception.UnidadesIncompativeisException;
import java.math.BigDecimal;
import java.util.Objects;

public final class ConversorUnidadeMedida {

	private ConversorUnidadeMedida() {}

	public static BigDecimal converter(
			BigDecimal quantidade, UnidadeMedida origem, UnidadeMedida destino) {
		Objects.requireNonNull(quantidade, "Informe a quantidade a converter.");
		if (!saoCompativeis(origem, destino)) {
			throw new UnidadesIncompativeisException();
		}
		if (origem == destino) {
			return quantidade;
		}

		return origem == UnidadeMedida.QUILOGRAMA || origem == UnidadeMedida.LITRO
				? quantidade.movePointRight(3)
				: quantidade.movePointLeft(3);
	}

	public static boolean saoCompativeis(UnidadeMedida origem, UnidadeMedida destino) {
		if (origem == null || destino == null) {
			return false;
		}

		return switch (origem) {
			case GRAMA, QUILOGRAMA ->
					destino == UnidadeMedida.GRAMA || destino == UnidadeMedida.QUILOGRAMA;
			case MILILITRO, LITRO ->
					destino == UnidadeMedida.MILILITRO || destino == UnidadeMedida.LITRO;
			case UNIDADE -> destino == UnidadeMedida.UNIDADE;
		};
	}
}
