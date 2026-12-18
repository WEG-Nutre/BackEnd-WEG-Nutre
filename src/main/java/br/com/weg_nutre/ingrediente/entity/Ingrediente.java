package br.com.weg_nutre.ingrediente.entity;

import br.com.weg_nutre.ingrediente.enums.Alergeno;
import br.com.weg_nutre.ingrediente.enums.UnidadeMedida;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "tb_ingrediente", schema = "public")
public class Ingrediente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_ingrediente", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@Column(name = "nome", nullable = false, length = 150)
	private String nome;

	@PositiveOrZero
	@Column(name = "preco_referencia", nullable = false, precision = 14, scale = 4)
	private BigDecimal precoReferencia;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "unidade_referencia", nullable = false, columnDefinition = "unidade_medida")
	private UnidadeMedida unidadeReferencia;

	@Positive
	@Column(name = "quantidade_referencia", nullable = false, precision = 14, scale = 4)
	private BigDecimal quantidadeReferencia;

	@ColumnDefault("false")
	@Column(name = "vegetariano", nullable = false)
	private boolean vegetariano;

	@PositiveOrZero
	@Column(name = "calorias", precision = 12, scale = 3)
	private BigDecimal calorias;

	@PositiveOrZero
	@Column(name = "proteinas", precision = 12, scale = 3)
	private BigDecimal proteinas;

	@PositiveOrZero
	@Column(name = "gorduras", precision = 12, scale = 3)
	private BigDecimal gorduras;

	@PositiveOrZero
	@Column(name = "carboidratos", precision = 12, scale = 3)
	private BigDecimal carboidratos;

	@Column(name = "contem_acucar", nullable = false)
	private boolean contemAcucar;

	@ElementCollection
	@CollectionTable(
			name = "tb_ingrediente_alergeno",
			schema = "public",
			joinColumns = @JoinColumn(name = "id_ingrediente", nullable = false))
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "alergeno", nullable = false, columnDefinition = "alergeno")
	private Set<Alergeno> alergenos = new HashSet<>();

	public Ingrediente(boolean contemAcucar) {
		this.contemAcucar = contemAcucar;
	}
}
