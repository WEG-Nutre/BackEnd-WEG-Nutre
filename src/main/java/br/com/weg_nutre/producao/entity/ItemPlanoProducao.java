package br.com.weg_nutre.producao.entity;

import br.com.weg_nutre.cardapio.entity.ItemCardapio;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tb_item_plano_producao", schema = "public")
public class ItemPlanoProducao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_item_producao", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_item_cardapio", nullable = false, unique = true)
	private ItemCardapio itemCardapio;

	@PositiveOrZero
	@Column(name = "porcoes_previstas", nullable = false)
	private int porcoesPrevistas;
}
