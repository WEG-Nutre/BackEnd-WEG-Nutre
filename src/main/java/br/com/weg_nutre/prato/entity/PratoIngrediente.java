package br.com.weg_nutre.prato.entity;

import br.com.weg_nutre.ingrediente.entity.Ingrediente;
import br.com.weg_nutre.ingrediente.enums.UnidadeMedida;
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
		name = "tb_prato_ingrediente",
		schema = "public",
		uniqueConstraints =
				@UniqueConstraint(
						name = "uq_prato_ingrediente_receita",
						columnNames = {"id_prato", "id_ingrediente"}),
		indexes = {
			@Index(name = "idx_prato_ingrediente_prato", columnList = "id_prato"),
			@Index(name = "idx_prato_ingrediente_ingrediente", columnList = "id_ingrediente")
		})
public class PratoIngrediente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_prato_ingrediente", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_prato", nullable = false)
	private Prato prato;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_ingrediente", nullable = false)
	private Ingrediente ingrediente;

	@Positive
	@Column(name = "quantidade_por_porcao", nullable = false, precision = 14, scale = 4)
	private BigDecimal quantidadePorPorcao;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "unidade_usada", nullable = false, columnDefinition = "unidade_medida")
	private UnidadeMedida unidadeUsada;

	public void setPrato(Prato novoPrato) {
		if (prato == novoPrato) {
			return;
		}
		if (prato != null) {
			prato.desvincularIngrediente(this);
		}
		prato = novoPrato;
		if (prato != null) {
			prato.vincularIngrediente(this);
		}
	}
}
