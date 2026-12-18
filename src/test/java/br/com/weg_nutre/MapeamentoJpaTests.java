package br.com.weg_nutre;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.weg_nutre.avaliacao.entity.AvaliacaoCardapio;
import br.com.weg_nutre.avaliacao.entity.AvaliacaoEnum;
import br.com.weg_nutre.avaliacao.entity.LocalRefeicao;
import br.com.weg_nutre.cardapio.entity.Cardapio;
import br.com.weg_nutre.cardapio.entity.ItemCardapio;
import br.com.weg_nutre.cardapio.enums.PosicaoCardapio;
import br.com.weg_nutre.cardapio.enums.StatusCardapio;
import br.com.weg_nutre.custo.entity.LimiteGastoMensal;
import br.com.weg_nutre.ingrediente.entity.Ingrediente;
import br.com.weg_nutre.ingrediente.enums.Alergeno;
import br.com.weg_nutre.ingrediente.enums.UnidadeMedida;
import br.com.weg_nutre.prato.entity.Prato;
import br.com.weg_nutre.prato.entity.PratoIngrediente;
import br.com.weg_nutre.prato.enums.CategoriaPrato;
import br.com.weg_nutre.producao.entity.ItemPlanoProducao;
import br.com.weg_nutre.registrooperacional.entity.RegistroOperacional;
import br.com.weg_nutre.usuario.entity.Chefe;
import br.com.weg_nutre.usuario.entity.Colaborador;
import br.com.weg_nutre.usuario.entity.Nutricionista;
import br.com.weg_nutre.usuario.entity.TI;
import br.com.weg_nutre.usuario.entity.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Testcontainers
@Transactional
class MapeamentoJpaTests {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

	@DynamicPropertySource
	static void configurarBanco(DynamicPropertyRegistry propriedades) {
		propriedades.add("spring.datasource.url", POSTGRES::getJdbcUrl);
		propriedades.add("spring.datasource.username", POSTGRES::getUsername);
		propriedades.add("spring.datasource.password", POSTGRES::getPassword);
	}

	@PersistenceContext private EntityManager em;
	@Autowired private JdbcTemplate banco;

	@Test
	void deveManterValoresEOrdemDosEnumsDoPostgres() {
		conferirEnum("alergeno", Alergeno.values());
		conferirEnum("unidade_medida", UnidadeMedida.values());
		conferirEnum("categoria_prato", CategoriaPrato.values());
		conferirEnum("posicao_cardapio", PosicaoCardapio.values());
		conferirEnum("status_cardapio", StatusCardapio.values());
		conferirEnum("avaliacao_enum", AvaliacaoEnum.values());
		conferirEnum("local_refeicao", LocalRefeicao.values());
	}

	private void conferirEnum(String tipo, Enum<?>[] valores) {
		List<String> rotulos =
				banco.queryForList(
						"""
				SELECT enumlabel::text FROM pg_enum
				WHERE enumtypid = CAST(? AS regtype)
				ORDER BY enumsortorder
				""",
						String.class,
						"public." + tipo);
		assertThat(rotulos)
				.as(tipo)
				.containsExactlyElementsOf(Arrays.stream(valores).map(Enum::name).toList());
	}

	@ParameterizedTest
	@ValueSource(booleans = {true, false})
	void devePreservarClassificacaoDeAcucarEComposicaoDaReceita(boolean contemAcucar) {
		Ingrediente ingrediente = ingrediente(contemAcucar);
		ingrediente.getAlergenos().addAll(Set.of(Alergeno.LEITE, Alergeno.SOJA));
		em.persist(ingrediente);
		Prato prato = prato(contemAcucar);
		em.persist(prato);
		em.persist(compor(prato, ingrediente));
		assertThat(prato.listarAlergenos())
				.containsExactlyInAnyOrder(Alergeno.LEITE, Alergeno.SOJA);
		em.flush();
		em.clear();

		Prato salvo = em.find(Prato.class, prato.getId());
		assertThat(salvo.isContemAcucar()).isEqualTo(contemAcucar);
		assertThat(salvo.getCategoria()).isEqualTo(CategoriaPrato.SOBREMESA);
		assertThat(salvo.getCalorias()).isNull();
		assertThat(salvo.listarAlergenos())
				.containsExactlyInAnyOrder(Alergeno.LEITE, Alergeno.SOJA);
		assertThat(salvo.getIngredientes()).hasSize(1);
		PratoIngrediente item = salvo.getIngredientes().getFirst();
		assertThat(item.getUnidadeUsada()).isEqualTo(UnidadeMedida.MILILITRO);
		assertThat(item.getQuantidadePorPorcao()).isEqualByComparingTo("20.1234");
		assertThat(item.getIngrediente().isContemAcucar()).isEqualTo(contemAcucar);
		assertThat(item.getIngrediente().getUnidadeReferencia()).isEqualTo(UnidadeMedida.LITRO);
		assertThat(item.getIngrediente().isVegetariano()).isFalse();
		assertThat(item.getIngrediente().getProteinas()).isNull();
	}

	@Test
	void deveRecusarIngredienteRepetidoNaMesmaReceita() {
		Ingrediente ingrediente = ingrediente(false);
		Prato prato = prato(false);
		em.persist(ingrediente);
		em.persist(prato);
		em.persist(compor(prato, ingrediente));
		em.flush();

		assertThatThrownBy(
						() -> {
							em.persist(compor(prato, ingrediente));
							em.flush();
						})
				.isInstanceOfSatisfying(
						ConstraintViolationException.class,
						erro ->
								assertThat(erro.getConstraintName())
										.isEqualTo("uq_prato_ingrediente_receita"));
	}

	@Test
	void deveCompartilharChaveEntreUsuarioESeuPerfil() {
		Chefe chefe = usuario(new Chefe(), "chefe");
		TI ti = usuario(new TI(), "ti");
		em.persist(chefe);
		em.persist(ti);
		em.flush();
		em.clear();

		assertThat(em.find(Usuario.class, chefe.getId())).isInstanceOf(Chefe.class);
		assertThat(em.find(Usuario.class, ti.getId())).isInstanceOf(TI.class);
	}

	@Test
	void devePersistirCompetenciaNoPrimeiroDiaDoMes() {
		LimiteGastoMensal limite = new LimiteGastoMensal();
		limite.setCompetencia(YearMonth.of(2026, 12));
		limite.setLimiteMedia(new BigDecimal("12.34"));
		em.persist(limite);
		em.flush();
		em.clear();

		assertThat(
						banco.queryForObject(
								"SELECT competencia FROM tb_limite_gasto_mensal WHERE id_limite = ?",
								LocalDate.class,
								limite.getId()))
				.isEqualTo(LocalDate.of(2026, 12, 1));
		LimiteGastoMensal salvo = em.find(LimiteGastoMensal.class, limite.getId());
		assertThat(salvo.getCompetencia()).isEqualTo(limite.getCompetencia());
		assertThat(salvo.getLimiteMedia()).isEqualByComparingTo("12.34");
	}

	@Test
	void deveIniciarEmMontagemSemCustoOuPorcaoAprovados() {
		Cardapio cardapio = criarCardapio();
		ItemCardapio item = adicionarPrato(cardapio, PosicaoCardapio.SOBREMESA);
		assertThat(cardapio.getItens()).containsExactly(item);
		em.flush();
		em.clear();

		Cardapio salvo = em.find(Cardapio.class, cardapio.getId());
		assertThat(salvo.getStatus()).isEqualTo(StatusCardapio.EM_MONTAGEM);
		assertThat(salvo.getRefeicoesPlanejadas()).isNull();
		assertThat(salvo.getNutricionista().getCrn()).isEqualTo("CRN01");
		ItemCardapio sobremesa = salvo.getItens().getFirst();
		assertThat(sobremesa.getCustoAprovadoPorPorcao()).isNull();
		assertThat(sobremesa.getPorcaoGramas()).isNull();
	}

	@Test
	void devePreservarEstadoProntoAoAjustarProducaoAntesDaAprovacao() {
		Cardapio cardapio = criarCardapio();
		ItemPlanoProducao plano = planejarCardapio(cardapio).get(PosicaoCardapio.SOBREMESA);
		em.flush();
		em.clear();

		ItemPlanoProducao editado = em.find(ItemPlanoProducao.class, plano.getId());
		editado.setPorcoesPrevistas(95);
		em.flush();
		em.clear();

		ItemPlanoProducao salvo = em.find(ItemPlanoProducao.class, plano.getId());
		assertThat(salvo.getPorcoesPrevistas()).isEqualTo(95);
		ItemCardapio item = salvo.getItemCardapio();
		assertThat(item.getCardapio().getId()).isEqualTo(cardapio.getId());
		assertThat(item.getCardapio().getStatus()).isEqualTo(StatusCardapio.PRONTO_PARA_APROVACAO);
		assertThat(item.getPosicao()).isEqualTo(PosicaoCardapio.SOBREMESA);
		assertThat(item.getCustoAprovadoPorPorcao()).isNull();
		assertThat(item.getPorcaoGramas()).isNull();
	}

	@Test
	void devePreservarCustoEPorcaoAprovadosQuandoOCatalogoMudar() {
		Cardapio cardapio = criarCardapio();
		ItemCardapio item =
				planejarCardapio(cardapio).get(PosicaoCardapio.SOBREMESA).getItemCardapio();
		Ingrediente ingrediente = ingrediente(false);
		ingrediente.setPrecoReferencia(new BigDecimal("12.3450"));
		em.persist(ingrediente);
		PratoIngrediente receita = compor(item.getPrato(), ingrediente);
		receita.setQuantidadePorPorcao(new BigDecimal("100.0000"));
		em.persist(receita);
		gravarValoresAprovados(cardapio);
		em.flush();
		em.clear();

		em.find(Ingrediente.class, ingrediente.getId())
				.setPrecoReferencia(new BigDecimal("20.0000"));
		em.find(Prato.class, item.getPrato().getId()).setPorcaoGramas(new BigDecimal("120.000"));
		em.flush();
		em.clear();

		ItemCardapio salvo = em.find(ItemCardapio.class, item.getId());
		assertThat(salvo.getCardapio().getStatus()).isEqualTo(StatusCardapio.APROVADO);
		assertThat(salvo.getPrato().getPorcaoGramas()).isEqualByComparingTo("120.000");
		assertThat(
						salvo.getPrato()
								.getIngredientes()
								.getFirst()
								.getIngrediente()
								.getPrecoReferencia())
				.isEqualByComparingTo("20.0000");
		assertThat(salvo.getCustoAprovadoPorPorcao()).isEqualByComparingTo("1.2345");
		assertThat(salvo.getPorcaoGramas()).isEqualByComparingTo("80.125");
	}

	@Test
	void deveRelacionarRegistroEAvaliacaoAoCardapioAprovado() {
		Cardapio cardapio = criarCardapio();
		planejarCardapio(cardapio);
		gravarValoresAprovados(cardapio);
		em.flush();

		Colaborador colaborador = usuario(new Colaborador(), "colaborador");
		colaborador.setMatricula("C01");
		em.persist(colaborador);
		RegistroOperacional registro = new RegistroOperacional();
		registro.setCardapio(cardapio);
		registro.setPublicoAtendido(95);
		registro.setDescarteKg(new BigDecimal("0.1234"));
		registro.setSobrasProducaoKg(new BigDecimal("0.4000"));
		em.persist(registro);

		AvaliacaoCardapio avaliacao = new AvaliacaoCardapio();
		avaliacao.setCardapio(cardapio);
		avaliacao.setColaborador(colaborador);
		avaliacao.setAvaliacao(AvaliacaoEnum.MEDIO);
		avaliacao.setLocal(LocalRefeicao.PF2);
		em.persist(avaliacao);
		em.flush();
		em.clear();

		Cardapio salvo = em.find(Cardapio.class, cardapio.getId());
		assertThat(salvo.getStatus()).isEqualTo(StatusCardapio.APROVADO);
		assertThat(salvo.getItens()).hasSize(PosicaoCardapio.values().length);
		RegistroOperacional resultado = em.find(RegistroOperacional.class, registro.getId());
		assertThat(resultado.getCardapio()).isSameAs(salvo);
		assertThat(resultado.getPublicoAtendido()).isEqualTo(95);
		assertThat(resultado.getDescarteKg()).isEqualByComparingTo("0.1234");
		assertThat(resultado.getSobrasProducaoKg()).isEqualByComparingTo("0.4000");
		AvaliacaoCardapio resposta = em.find(AvaliacaoCardapio.class, avaliacao.getId());
		assertThat(resposta.getColaborador().getMatricula()).isEqualTo("C01");
		assertThat(resposta.getCardapio()).isSameAs(salvo);
		assertThat(resposta.getAvaliacao()).isEqualTo(AvaliacaoEnum.MEDIO);
		assertThat(resposta.getLocal()).isEqualTo(LocalRefeicao.PF2);
		assertThat(resposta.getComentario()).isNull();
	}

	private Cardapio criarCardapio() {
		Nutricionista nutricionista = usuario(new Nutricionista(), "nutri");
		nutricionista.setMatricula("N01");
		nutricionista.setCrn("CRN01");
		em.persist(nutricionista);
		Cardapio cardapio = new Cardapio();
		cardapio.setData(LocalDate.of(2025, 12, 17));
		cardapio.setNutricionista(nutricionista);
		em.persist(cardapio);
		return cardapio;
	}

	private ItemCardapio adicionarPrato(Cardapio cardapio, PosicaoCardapio posicao) {
		Prato prato = prato(posicao == PosicaoCardapio.SOBREMESA);
		prato.setNome(posicao.name());
		prato.setCategoria(
				switch (posicao) {
					case PROTEINA_1, PROTEINA_2 -> CategoriaPrato.PRINCIPAL;
					case OVO -> CategoriaPrato.OPCAO;
					case GUARNICAO -> CategoriaPrato.GUARNICAO;
					case SALADA_1, SALADA_2, SALADA_3, SALADA_4 -> CategoriaPrato.SALADA;
					case SOBREMESA -> CategoriaPrato.SOBREMESA;
					case ARROZ_BRANCO, FEIJAO_PRETO, ARROZ_VARIAVEL -> CategoriaPrato.BASE;
				});
		em.persist(prato);
		ItemCardapio item = new ItemCardapio();
		item.setPrato(prato);
		item.setPosicao(posicao);
		cardapio.adicionarItem(item);
		em.persist(item);
		return item;
	}

	private EnumMap<PosicaoCardapio, ItemPlanoProducao> planejarCardapio(Cardapio cardapio) {
		cardapio.setRefeicoesPlanejadas(100);
		var planos = new EnumMap<PosicaoCardapio, ItemPlanoProducao>(PosicaoCardapio.class);
		for (PosicaoCardapio posicao : PosicaoCardapio.values()) {
			ItemPlanoProducao plano = new ItemPlanoProducao();
			plano.setItemCardapio(adicionarPrato(cardapio, posicao));
			plano.setPorcoesPrevistas(
					switch (posicao) {
						case PROTEINA_1 -> 60;
						case PROTEINA_2 -> 50;
						case OVO -> 10;
						default -> 100;
					});
			em.persist(plano);
			planos.put(posicao, plano);
		}
		cardapio.setStatus(StatusCardapio.PRONTO_PARA_APROVACAO);
		return planos;
	}

	private void gravarValoresAprovados(Cardapio cardapio) {
		for (ItemCardapio item : cardapio.getItens()) {
			item.setPorcaoGramas(item.getPrato().getPorcaoGramas());
			item.setCustoAprovadoPorPorcao(new BigDecimal("1.2345"));
		}
		cardapio.setStatus(StatusCardapio.APROVADO);
	}

	private static <T extends Usuario> T usuario(T usuario, String nome) {
		usuario.setNome(nome);
		usuario.setEmail(nome + "@example.test");
		usuario.setSenhaHash("hash-teste");
		return usuario;
	}

	private static Ingrediente ingrediente(boolean contemAcucar) {
		Ingrediente ingrediente = new Ingrediente(contemAcucar);
		ingrediente.setNome("Bebida de soja");
		ingrediente.setPrecoReferencia(new BigDecimal("5.6789"));
		ingrediente.setQuantidadeReferencia(BigDecimal.ONE);
		ingrediente.setUnidadeReferencia(UnidadeMedida.LITRO);
		return ingrediente;
	}

	private static Prato prato(boolean contemAcucar) {
		Prato prato = new Prato(contemAcucar);
		prato.setNome("Pudim");
		prato.setCategoria(CategoriaPrato.SOBREMESA);
		prato.setPorcaoGramas(new BigDecimal("80.125"));
		return prato;
	}

	private static PratoIngrediente compor(Prato prato, Ingrediente ingrediente) {
		PratoIngrediente item = new PratoIngrediente();
		item.setIngrediente(ingrediente);
		item.setQuantidadePorPorcao(new BigDecimal("20.1234"));
		item.setUnidadeUsada(UnidadeMedida.MILILITRO);
		prato.adicionarIngrediente(item);
		return item;
	}
}
