package br.com.weg_nutre.custo.entity;

import br.com.weg_nutre.custo.mapper.YearMonthConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.YearMonth;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tb_limite_gasto_mensal", schema = "public")
public class LimiteGastoMensal {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_limite", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@Convert(converter = YearMonthConverter.class)
	@Column(name = "competencia", nullable = false, unique = true)
	private YearMonth competencia;

	@PositiveOrZero
	@Column(name = "limite_media", nullable = false, precision = 12, scale = 2)
	private BigDecimal limiteMedia;
}
