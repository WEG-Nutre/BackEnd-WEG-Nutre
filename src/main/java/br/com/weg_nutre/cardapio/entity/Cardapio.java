package br.com.weg_nutre.cardapio.entity;

import br.com.weg_nutre.cardapio.enums.StatusCardapio;
import br.com.weg_nutre.usuario.entity.Nutricionista;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(
		name = "tb_cardapio",
		schema = "public",
		indexes = {@Index(name = "idx_cardapio_nutricionista", columnList = "id_nutricionista")})
public class Cardapio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_cardapio", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_nutricionista", nullable = false)
	private Nutricionista nutricionista;

	@Column(name = "data", nullable = false, unique = true)
	private LocalDate data;

	@ColumnDefault("'EM_MONTAGEM'")
	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "status", nullable = false, columnDefinition = "status_cardapio")
	private StatusCardapio status = StatusCardapio.EM_MONTAGEM;

	@PositiveOrZero
	@Column(name = "refeicoes_planejadas")
	private Integer refeicoesPlanejadas;

	@OneToMany(mappedBy = "cardapio")
	@Setter(AccessLevel.NONE)
	private List<ItemCardapio> itens = new ArrayList<>();

	public List<ItemCardapio> getItens() {
		return Collections.unmodifiableList(itens);
	}

	public void adicionarItem(ItemCardapio item) {
		item.setCardapio(this);
	}

	void vincularItem(ItemCardapio item) {
		itens.add(item);
	}

	void desvincularItem(ItemCardapio item) {
		itens.remove(item);
	}
}
