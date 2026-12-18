package br.com.weg_nutre.avaliacao.entity;

import br.com.weg_nutre.cardapio.entity.Cardapio;
import br.com.weg_nutre.usuario.entity.Colaborador;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Setter
@Entity
@Table(
		name = "tb_avaliacao_cardapio",
		schema = "public",
		uniqueConstraints = @UniqueConstraint(columnNames = {"id_colaborador", "id_cardapio"}),
		indexes = {@Index(name = "idx_avaliacao_cardapio_cardapio", columnList = "id_cardapio")})
public class AvaliacaoCardapio {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_avaliacao", nullable = false)
	@Setter(AccessLevel.NONE)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_colaborador", nullable = false)
	private Colaborador colaborador;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_cardapio", nullable = false)
	private Cardapio cardapio;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "avaliacao", nullable = false, columnDefinition = "avaliacao_enum")
	private AvaliacaoEnum avaliacao;

	@Column(name = "comentario", columnDefinition = "text")
	private String comentario;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.NAMED_ENUM)
	@Column(name = "local", nullable = false, columnDefinition = "local_refeicao")
	private LocalRefeicao local;
}
