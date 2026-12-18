package br.com.weg_nutre.prato.entity;

import br.com.weg_nutre.ingrediente.enums.Alergeno;
import br.com.weg_nutre.prato.enums.CategoriaPrato;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(name = "tb_prato", schema = "public")
public class Prato {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_prato", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@Column(name = "nome", nullable = false, length = 150)
	private String nome;

	@Column(name = "descricao", columnDefinition = "text")
	private String descricao;

	@Positive
	@Column(name = "porcao_gramas", nullable = false, precision = 12, scale = 3)
	private BigDecimal porcaoGramas;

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

	@Column(name = "contem_acucar")
	private Boolean contemAcucar;

	@Column(name = "modo_de_preparo", columnDefinition = "text")
	private String modoDePreparo;

	@Column(name = "foto_url", columnDefinition = "text")
	private String fotoUrl;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "categoria", nullable = false, columnDefinition = "categoria_prato")
	private CategoriaPrato categoria;

	@OneToMany(mappedBy = "prato")
	private List<PratoIngrediente> ingredientes = new ArrayList<>();

	public Set<Alergeno> listarAlergenos() {
		Set<Alergeno> alergenos = new HashSet<>();
		for (PratoIngrediente item : ingredientes) {
			alergenos.addAll(item.getIngrediente().getAlergenos());
		}
		return alergenos;
	}
}
