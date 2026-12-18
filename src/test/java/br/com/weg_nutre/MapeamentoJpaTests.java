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
	void deveRelacionarCardapioComProducaoRegistroEAvaliacao() {
		Nutricionista nutricionista = usuario(new Nutricionista(), "nutri");
		nutricionista.setMatricula("N01");
		nutricionista.setCrn("CRN01");
		em.persist(nutricionista);
		Colaborador colaborador = usuario(new Colaborador(), "colaborador");
		colaborador.setMatricula("C01");
		em.persist(colaborador);

		Cardapio cardapio = new Cardapio();
		cardapio.setData(LocalDate.of(2026, 12, 17));
		cardapio.setNutricionista(nutricionista);
		em.persist(cardapio);
		Prato prato = prato(false);
		em.persist(prato);
		ItemCardapio item = new ItemCardapio();
		item.setCardapio(cardapio);
		item.setPrato(prato);
		item.setPosicao(PosicaoCardapio.SOBREMESA);
		item.setPorcaoGramas(new BigDecimal("80.125"));
		item.setCustoAprovadoPorPorcao(new BigDecimal("1.2345"));
		em.persist(item);

		ItemPlanoProducao producao = new ItemPlanoProducao();
		producao.setItemCardapio(item);
		producao.setPorcoesPrevistas(100);
		em.persist(producao);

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
		assertThat(salvo.getNutricionista().getCrn()).isEqualTo("CRN01");
		assertThat(salvo.getStatus()).isEqualTo(StatusCardapio.EM_MONTAGEM);
		assertThat(salvo.getRefeicoesPlanejadas()).isNull();
		assertThat(salvo.getItens()).hasSize(1);
		ItemPlanoProducao plano = em.find(ItemPlanoProducao.class, producao.getId());
		assertThat(plano.getPorcoesPrevistas()).isEqualTo(100);
		assertThat(plano.getItemCardapio()).isSameAs(salvo.getItens().getFirst());
		assertThat(plano.getItemCardapio().getPrato().getId()).isEqualTo(prato.getId());
		assertThat(plano.getItemCardapio().getPosicao()).isEqualTo(PosicaoCardapio.SOBREMESA);
		assertThat(plano.getItemCardapio().getPorcaoGramas()).isEqualByComparingTo("80.125");
		assertThat(plano.getItemCardapio().getCustoAprovadoPorPorcao())
				.isEqualByComparingTo("1.2345");
		RegistroOperacional resultado = em.find(RegistroOperacional.class, registro.getId());
		assertThat(resultado.getCardapio()).isSameAs(salvo);
		assertThat(resultado.getDescarteKg()).isEqualByComparingTo("0.1234");
		assertThat(resultado.getSobrasProducaoKg()).isEqualByComparingTo("0.4000");
		AvaliacaoCardapio resposta = em.find(AvaliacaoCardapio.class, avaliacao.getId());
		assertThat(resposta.getColaborador().getMatricula()).isEqualTo("C01");
		assertThat(resposta.getCardapio()).isSameAs(salvo);
		assertThat(resposta.getAvaliacao()).isEqualTo(AvaliacaoEnum.MEDIO);
		assertThat(resposta.getLocal()).isEqualTo(LocalRefeicao.PF2);
		assertThat(resposta.getComentario()).isNull();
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
