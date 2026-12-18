package br.com.weg_nutre.prato.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.weg_nutre.ingrediente.enums.UnidadeMedida;
import br.com.weg_nutre.prato.exception.UnidadesIncompativeisException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ConversorUnidadeMedidaTests {

	@ParameterizedTest
	@CsvSource({
		"50, GRAMA, QUILOGRAMA, 0.05",
		"1.25, QUILOGRAMA, GRAMA, 1250",
		"250, MILILITRO, LITRO, 0.25",
		"0.75, LITRO, MILILITRO, 750",
		"0.0001, GRAMA, QUILOGRAMA, 0.0000001"
	})
	void converteSemArredondar(
			BigDecimal quantidade,
			UnidadeMedida origem,
			UnidadeMedida destino,
			BigDecimal esperado) {
		assertThat(ConversorUnidadeMedida.saoCompativeis(origem, destino)).isTrue();
		assertThat(ConversorUnidadeMedida.converter(quantidade, origem, destino))
				.isEqualByComparingTo(esperado);
	}

	@ParameterizedTest
	@EnumSource(UnidadeMedida.class)
	void preservaQuantidadeNaMesmaUnidade(UnidadeMedida unidade) {
		BigDecimal quantidade = new BigDecimal("2.0000");
		assertThat(ConversorUnidadeMedida.saoCompativeis(unidade, unidade)).isTrue();
		assertThat(ConversorUnidadeMedida.converter(quantidade, unidade, unidade))
				.isEqualTo(quantidade);
	}

	@ParameterizedTest
	@CsvSource({
		"GRAMA, MILILITRO",
		"GRAMA, LITRO",
		"QUILOGRAMA, MILILITRO",
		"QUILOGRAMA, LITRO",
		"UNIDADE, GRAMA",
		"UNIDADE, QUILOGRAMA",
		"UNIDADE, MILILITRO",
		"UNIDADE, LITRO"
	})
	void rejeitaUnidadesIncompativeisNosDoisSentidos(
			UnidadeMedida primeira, UnidadeMedida segunda) {
		verificarIncompatibilidade(primeira, segunda);
		verificarIncompatibilidade(segunda, primeira);
	}

	@Test
	void rejeitaUnidadeAusente() {
		verificarIncompatibilidade(null, UnidadeMedida.GRAMA);
		verificarIncompatibilidade(UnidadeMedida.GRAMA, null);
		verificarIncompatibilidade(null, null);
	}

	private void verificarIncompatibilidade(UnidadeMedida origem, UnidadeMedida destino) {
		assertThat(ConversorUnidadeMedida.saoCompativeis(origem, destino)).isFalse();
		assertThatThrownBy(() -> ConversorUnidadeMedida.converter(BigDecimal.ONE, origem, destino))
				.isInstanceOf(UnidadesIncompativeisException.class);
	}
}
