package br.com.weg_nutre.registrooperacional.entity;

import br.com.weg_nutre.cardapio.entity.Cardapio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tb_registro_operacional", schema = "public")
public class RegistroOperacional {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_registro", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_cardapio", nullable = false, unique = true)
	private Cardapio cardapio;

	@PositiveOrZero
	@Column(name = "publico_atendido", nullable = false)
	private int publicoAtendido;

	@PositiveOrZero
	@Column(name = "descarte_kg", nullable = false, precision = 14, scale = 4)
	private BigDecimal descarteKg;

	@PositiveOrZero
	@Column(name = "sobras_producao_kg", nullable = false, precision = 14, scale = 4)
	private BigDecimal sobrasProducaoKg;
}
