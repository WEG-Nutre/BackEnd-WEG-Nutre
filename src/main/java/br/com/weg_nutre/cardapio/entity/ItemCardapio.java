package br.com.weg_nutre.cardapio.entity;

import br.com.weg_nutre.cardapio.enums.PosicaoCardapio;
import br.com.weg_nutre.prato.entity.Prato;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(
		name = "tb_item_cardapio",
		schema = "public",
		uniqueConstraints = @UniqueConstraint(columnNames = {"id_cardapio", "posicao"}),
		indexes = {@Index(name = "idx_item_cardapio_prato", columnList = "id_prato")})
public class ItemCardapio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_item_cardapio", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_cardapio", nullable = false)
	private Cardapio cardapio;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_prato", nullable = false)
	private Prato prato;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "posicao", nullable = false, columnDefinition = "posicao_cardapio")
	private PosicaoCardapio posicao;

	@PositiveOrZero
	@Column(name = "custo_aprovado_por_porcao", precision = 14, scale = 4)
	private BigDecimal custoAprovadoPorPorcao;

	@Positive
	@Column(name = "porcao_aprovada_gramas", precision = 12, scale = 3)
	private BigDecimal porcaoGramas;

	public void setCardapio(Cardapio novoCardapio) {
		if (cardapio == novoCardapio) {
			return;
		}
		if (cardapio != null) {
			cardapio.desvincularItem(this);
		}
		cardapio = novoCardapio;
		if (cardapio != null) {
			cardapio.vincularItem(this);
		}
	}
}
