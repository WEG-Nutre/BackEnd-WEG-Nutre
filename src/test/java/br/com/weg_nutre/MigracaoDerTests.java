package br.com.weg_nutre;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class MigracaoDerTests {

	@Container
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

	private DriverManagerDataSource dados;
	private JdbcTemplate banco;

	@BeforeEach
	void criarBancoIsolado() {
		String nome = "teste_" + UUID.randomUUID().toString().replace("-", "");
		JdbcTemplate admin = new JdbcTemplate(dadosDe(POSTGRES.getJdbcUrl()));
		admin.execute("CREATE DATABASE " + nome);

		String url =
				"jdbc:postgresql://"
						+ POSTGRES.getHost()
						+ ":"
						+ POSTGRES.getMappedPort(5432)
						+ "/"
						+ nome;
		dados = dadosDe(url);
		banco = new JdbcTemplate(dados);
	}

	@Test
	void deveCriarOTotalDeTabelasDoDerEmBancoVazio() {
		Flyway flyway = flyway().load();
		assertThat(flyway.migrate().migrationsExecuted).isEqualTo(6);
		flyway.validate();

		assertThat(
						banco.queryForList(
								"""
		SELECT table_name FROM information_schema.tables
		WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history'
		""",
								String.class))
				.containsExactlyInAnyOrder(
						"tb_usuario",
						"tb_nutricionista",
						"tb_colaborador",
						"tb_chefe",
						"tb_ti",
						"tb_limite_gasto_mensal",
						"tb_cardapio",
						"tb_item_cardapio",
						"tb_item_plano_producao",
						"tb_registro_operacional",
						"tb_avaliacao_cardapio",
						"tb_prato",
						"tb_ingrediente",
						"tb_prato_ingrediente",
						"tb_ingrediente_alergeno");
		assertThat(
						banco.queryForObject(
								"""
		SELECT COUNT(*) FROM information_schema.columns
		WHERE table_schema = 'public' AND data_type = 'bigint' AND identity_generation = 'ALWAYS'
		""",
								Integer.class))
				.isEqualTo(10);
		assertThat(
						banco.queryForList(
								"""
		SELECT enumlabel::text FROM pg_enum
		WHERE enumtypid = 'public.posicao_cardapio'::regtype
		""",
								String.class))
				.containsExactlyInAnyOrder(
						"PROTEINA_1",
						"PROTEINA_2",
						"OVO",
						"GUARNICAO",
						"SALADA_1",
						"SALADA_2",
						"SALADA_3",
						"SALADA_4",
						"SOBREMESA",
						"ARROZ_BRANCO",
						"FEIJAO_PRETO",
						"ARROZ_VARIAVEL");
	}

	@Test
	void deveRejeitarDuplicidadesEReferenciasInvalidasDoNovoDer() {
		flyway().load().migrate();
		banco.execute(
				"""
				INSERT INTO tb_usuario (nome, email, senha_hash) VALUES
					('Nutri', 'nutri@example.test', 'hash-teste'),
					('Colaborador', 'colaborador@example.test', 'hash-teste'),
					('TI', 'ti@example.test', 'hash-teste');
				INSERT INTO tb_nutricionista VALUES (1, 'N001', 'CRN001');
				INSERT INTO tb_colaborador VALUES (2, 'C001');
				INSERT INTO tb_ti VALUES (3);
				INSERT INTO tb_cardapio (id_nutricionista, data) VALUES (1, DATE '2026-12-15');
				INSERT INTO tb_prato (nome, porcao_gramas, categoria, contem_acucar)
					VALUES ('Arroz', 80, 'BASE', FALSE);
				INSERT INTO tb_ingrediente (nome, preco_referencia, unidade_referencia, quantidade_referencia, contem_acucar)
					VALUES ('Arroz cru', 6, 'QUILOGRAMA', 1, FALSE);
				INSERT INTO tb_ingrediente_alergeno VALUES (1, 'SOJA');
				INSERT INTO tb_item_cardapio (id_cardapio, id_prato, posicao)
					SELECT 1, 1, UNNEST(ENUM_RANGE(NULL::posicao_cardapio));
				INSERT INTO tb_item_plano_producao (id_item_cardapio, porcoes_previstas) VALUES (1, 500);
				INSERT INTO tb_avaliacao_cardapio (id_colaborador, id_cardapio, avaliacao, local)
					VALUES (2, 1, 'BOM', 'PF1');
				INSERT INTO tb_registro_operacional (id_cardapio, publico_atendido, descarte_kg, sobras_producao_kg)
					VALUES (1, 400, 0.1234, 1.2345);
				INSERT INTO tb_limite_gasto_mensal (competencia, limite_media) VALUES (DATE '2026-12-01', 8.91);
				""");

		assertThat(banco.queryForObject("SELECT COUNT(*) FROM tb_item_cardapio", Integer.class))
				.isEqualTo(12);
		assertThat(
						banco.queryForObject(
								"SELECT descarte_kg::text FROM tb_registro_operacional",
								String.class))
				.isEqualTo("0.1234");

		verificarErro(
				"INSERT INTO tb_usuario (nome, email, senha_hash) VALUES ('Outro', 'nutri@example.test', 'hash')",
				"23505");
		verificarErro("INSERT INTO tb_nutricionista VALUES (3, 'N001', 'CRN002')", "23505");
		verificarErro("INSERT INTO tb_nutricionista VALUES (3, 'N002', 'CRN001')", "23505");
		verificarErro("INSERT INTO tb_colaborador VALUES (3, 'C001')", "23505");
		verificarErro(
				"INSERT INTO tb_cardapio (id_nutricionista, data) VALUES (1, DATE '2026-12-15')",
				"23505");
		verificarErro(
				"INSERT INTO tb_cardapio (id_nutricionista, data) VALUES (2, DATE '2026-12-16')",
				"23503");
		verificarErro("INSERT INTO tb_chefe VALUES (99)", "23503");
		verificarErro("INSERT INTO tb_ingrediente_alergeno VALUES (1, 'SOJA')", "23505");
		verificarErro(
				"INSERT INTO tb_item_cardapio (id_cardapio, id_prato, posicao) VALUES (1, 1, 'OVO')",
				"23505");
		verificarErro(
				"INSERT INTO tb_item_plano_producao (id_item_cardapio, porcoes_previstas) VALUES (1, 501)",
				"23505");
		verificarErro(
				"""
				INSERT INTO tb_avaliacao_cardapio (id_colaborador, id_cardapio, avaliacao, local)
				VALUES (2, 1, 'RUIM', 'PF2')
				""",
				"23505");
		verificarErro(
				"""
				INSERT INTO tb_registro_operacional (id_cardapio, publico_atendido, descarte_kg, sobras_producao_kg)
				VALUES (1, 400, 0, 0)
				""",
				"23505");
		verificarErro(
				"INSERT INTO tb_limite_gasto_mensal (competencia, limite_media) VALUES (DATE '2026-12-01', 9)",
				"23505");
	}

	@Test
	void deveExigirAvaliacaoELocalValidosAoAtualizarDaV2() {
		flyway().target("2").load().migrate();
		inserirCardapioEColaborador();

		Flyway flyway = flyway().load();
		assertThat(flyway.migrate().migrationsExecuted).isEqualTo(4);
		flyway.validate();

		assertThat(
						banco.queryForList(
								"""
		SELECT column_name FROM information_schema.columns
		WHERE table_schema = 'public' AND table_name = 'tb_avaliacao_cardapio'
		""",
								String.class))
				.containsExactlyInAnyOrder(
						"id_avaliacao",
						"id_colaborador",
						"id_cardapio",
						"comentario",
						"avaliacao",
						"local");
		assertThat(
						banco.queryForList(
								"SELECT UNNEST(ENUM_RANGE(NULL::public.avaliacao_enum))::text",
								String.class))
				.containsExactly("RUIM", "MEDIO", "BOM");
		assertThat(
						banco.queryForList(
								"SELECT UNNEST(ENUM_RANGE(NULL::public.local_refeicao))::text",
								String.class))
				.containsExactly("PF1", "PF2");

		String inserirAvaliacao =
				"""
				INSERT INTO tb_avaliacao_cardapio (id_colaborador, id_cardapio, avaliacao, local)
				""";
		verificarErro(inserirAvaliacao + "VALUES (2, 1, 'EXCELENTE', 'PF1')", "22P02");
		verificarErro(inserirAvaliacao + "VALUES (2, 1, 'BOM', 'PF3')", "22P02");
		verificarErro(inserirAvaliacao + "VALUES (2, 1, NULL, 'PF1')", "23502");
		verificarErro(inserirAvaliacao + "VALUES (2, 1, 'BOM', NULL)", "23502");

		banco.execute(inserirAvaliacao + "VALUES (2, 1, 'MEDIO', 'PF2')");
		assertThat(
						banco.queryForMap(
								"SELECT avaliacao::text AS avaliacao, local::text AS local FROM tb_avaliacao_cardapio"))
				.containsEntry("avaliacao", "MEDIO")
				.containsEntry("local", "PF2");
	}

	@Test
	void deveExigirClassificacaoDeAcucarEManterOsValoresDaV5() {
		flyway().target("5").load().migrate();
		String inserirPrato =
				"INSERT INTO tb_prato (nome, porcao_gramas, categoria, contem_acucar) VALUES ";
		String inserirIngrediente =
				"""
				INSERT INTO tb_ingrediente
					(nome, preco_referencia, unidade_referencia, quantidade_referencia, contem_acucar)
				VALUES
				""";
		banco.execute(inserirPrato + "('Bolo', 80, 'SOBREMESA', TRUE)");
		banco.execute(inserirIngrediente + "('Sal', 2, 'QUILOGRAMA', 1, FALSE)");

		Flyway flyway = flyway().load();
		assertThat(flyway.migrate().migrationsExecuted).isOne();
		flyway.validate();

		banco.execute(inserirPrato + "('Arroz', 80, 'BASE', FALSE)");
		banco.execute(inserirIngrediente + "('Açúcar', 5, 'QUILOGRAMA', 1, TRUE)");
		assertThat(
						banco.queryForList(
								"SELECT contem_acucar FROM tb_prato ORDER BY id_prato",
								Boolean.class))
				.containsExactly(true, false);
		assertThat(
						banco.queryForList(
								"SELECT contem_acucar FROM tb_ingrediente ORDER BY id_ingrediente",
								Boolean.class))
				.containsExactly(false, true);

		verificarErro(inserirPrato + "('Sopa', 100, 'PRINCIPAL', NULL)", "23502");
		verificarErro(inserirIngrediente + "('Alho', 10, 'QUILOGRAMA', 1, NULL)", "23502");
		verificarErro("UPDATE tb_prato SET contem_acucar = NULL", "23502");
		verificarErro("UPDATE tb_ingrediente SET contem_acucar = NULL", "23502");
		verificarErro(
				"INSERT INTO tb_prato (nome, porcao_gramas, categoria) VALUES ('Arroz', 80, 'BASE')",
				"23502");
		verificarErro(
				"""
				INSERT INTO tb_ingrediente (nome, preco_referencia, unidade_referencia, quantidade_referencia)
				VALUES ('Sal', 2, 'QUILOGRAMA', 1)
				""",
				"23502");
	}

	@Test
	void deveBloquearAV6AteClassificarIngredientesEPratosPendentes() {
		flyway().target("5").load().migrate();
		banco.execute(
				"""
				INSERT INTO tb_prato (nome, porcao_gramas, categoria) VALUES ('Bolo', 80, 'SOBREMESA');
				INSERT INTO tb_ingrediente (nome, preco_referencia, unidade_referencia, quantidade_referencia)
				VALUES ('Açúcar', 5, 'QUILOGRAMA', 1);
				""");
		Flyway flyway = flyway().load();
		assertThatThrownBy(flyway::migrate)
				.isInstanceOf(FlywayException.class)
				.hasMessageContaining("A V6 encontrou registros sem classificação");
		assertThat(banco.queryForObject("SELECT contem_acucar FROM tb_ingrediente", Boolean.class))
				.isNull();
		banco.execute("UPDATE tb_ingrediente SET contem_acucar = TRUE");
		assertThatThrownBy(flyway::migrate)
				.isInstanceOf(FlywayException.class)
				.hasMessageContaining("A V6 encontrou registros sem classificação");
		assertThat(banco.queryForObject("SELECT contem_acucar FROM tb_prato", Boolean.class))
				.isNull();
		banco.execute("UPDATE tb_prato SET contem_acucar = TRUE");
		assertThat(flyway.migrate().migrationsExecuted).isOne();
	}

	@Test
	void devePreservarAvaliacaoDaV2QuandoAV3ForBloqueada() {
		flyway().target("2").load().migrate();
		inserirCardapioEColaborador();
		banco.execute(
				"""
				INSERT INTO tb_avaliacao_cardapio (id_colaborador, id_cardapio, nota, comentario)
				VALUES (2, 1, 3, 'Avaliação anterior à V3')
				""");

		assertThatThrownBy(() -> flyway().load().migrate())
				.isInstanceOf(FlywayException.class)
				.hasMessageContaining("A V3 encontrou avaliações existentes");
		assertThat(banco.queryForMap("SELECT nota, comentario FROM tb_avaliacao_cardapio"))
				.containsEntry("nota", 3)
				.containsEntry("comentario", "Avaliação anterior à V3");
		assertThat(
						banco.queryForObject(
								"SELECT to_regtype('public.avaliacao_enum')::text", String.class))
				.isNull();
		assertThat(
						banco.queryForObject(
								"SELECT to_regtype('public.local_refeicao')::text", String.class))
				.isNull();
		assertThat(
						banco.queryForList(
								"SELECT version FROM flyway_schema_history ORDER BY installed_rank",
								String.class))
				.containsExactly("1", "2");
	}

	@Test
	void deveMigrarDadosCompativeisEPreservarVinculosOriginaisDaV1() {
		aplicarV1();
		inserirNutricionistaDaV1();
		banco.execute(
				"""
				INSERT INTO tb_usuario_ti (nome, email, login, password_hash)
				VALUES ('TI', 'ti@example.test', 'ti', 'hash-ti');
				INSERT INTO tb_usuario_colaborador (nome, email, login, password_hash, matricula)
				VALUES ('Colaborador', 'colaborador@example.test', 'colaborador', 'hash-colaborador', 'C001');

				INSERT INTO tb_ingrediente (nome, preco, "unidadeMedida", quantidade) VALUES
					('Arroz', 6.20, 'quilograma', 1),
					('Medida antiga', 4, 'CAIXA', 1),
					('Sem referência', 2, 'GRAMA', 0);
				INSERT INTO tb_prato (nome, preco, porcao_gramas, categoria_prato)
				VALUES ('Arroz cozido', 1, 80, 'Guarnição');
				INSERT INTO tb_prato_ingrediente (id_prato, id_ingrediente, porcao)
				SELECT prato.id_prato, ingrediente.id_ingrediente, 40
				FROM tb_prato prato CROSS JOIN tb_ingrediente ingrediente WHERE ingrediente.nome = 'Arroz';
				INSERT INTO tb_alergeno (nome) VALUES ('SOJA');
				INSERT INTO tb_prato_alergeno (id_prato, id_alergeno)
				SELECT prato.id_prato, alergeno.id_alergeno FROM tb_prato prato CROSS JOIN tb_alergeno alergeno;

				INSERT INTO tb_cardapio (nutricionista, data, "metaTetoCusto", aprovado, "quantidadeRefeicoes")
				SELECT id_usuario_nutricionista, dia, 8.91, aprovado, 500
				FROM tb_usuario_nutricionista
				CROSS JOIN (VALUES (DATE '2026-12-15', FALSE), (DATE '2026-12-16', TRUE)) AS dias(dia, aprovado);
				INSERT INTO tb_prato_cardapio (id_prato, id_cardapio)
				SELECT prato.id_prato, cardapio.id_cardapio FROM tb_prato prato CROSS JOIN tb_cardapio cardapio
				WHERE cardapio.aprovado;
				""");

		Flyway flyway = flyway().target("2").load();
		assertThat(flyway.migrate().migrationsExecuted).isOne();
		flyway.validate();
		assertThat(flyway.migrate().migrationsExecuted).isZero();

		assertThat(banco.queryForObject("SELECT COUNT(*) FROM tb_usuario", Integer.class))
				.isEqualTo(3);
		assertThat(
						banco.queryForObject(
								"""
		SELECT usuario.senha_hash
		FROM tb_usuario usuario JOIN tb_nutricionista nutricionista USING (id_usuario)
		WHERE nutricionista.crn = 'CRN001'
		""",
								String.class))
				.isEqualTo("hash-nutri");
		assertThat(banco.queryForObject("SELECT COUNT(*) FROM tb_ti", Integer.class)).isOne();
		assertThat(banco.queryForObject("SELECT matricula FROM tb_colaborador", String.class))
				.isEqualTo("C001");
		assertThat(banco.queryForObject("SELECT COUNT(*) FROM tb_ingrediente", Integer.class))
				.isOne();
		assertThat(
						banco.queryForObject(
								"SELECT unidade_referencia::text FROM tb_ingrediente",
								String.class))
				.isEqualTo("QUILOGRAMA");
		assertThat(banco.queryForObject("SELECT categoria::text FROM tb_prato", String.class))
				.isEqualTo("GUARNICAO");
		assertThat(
						banco.queryForObject(
								"""
		SELECT COUNT(*)
		FROM legado_v1.mapa_identificador mapa
		JOIN legado_v1.tb_ingrediente antigo ON antigo.id_ingrediente = mapa.id_v1
		JOIN tb_ingrediente novo ON novo.id_ingrediente = mapa.id_v2
		WHERE mapa.tabela_v1 = 'tb_ingrediente' AND antigo.nome = novo.nome
		""",
								Integer.class))
				.isOne();
		assertThat(banco.queryForObject("SELECT data::text FROM tb_cardapio", String.class))
				.isEqualTo("2026-12-15");
		assertThat(
						banco.queryForObject(
								"SELECT refeicoes_planejadas FROM tb_cardapio", Integer.class))
				.isEqualTo(500);
		assertThat(
						banco.queryForObject(
								"SELECT COUNT(*) FROM legado_v1.tb_cardapio", Integer.class))
				.isEqualTo(2);
		assertThat(
						banco.queryForObject(
								"SELECT COUNT(*) FROM legado_v1.tb_ingrediente", Integer.class))
				.isEqualTo(3);
		assertThat(
						banco.queryForObject(
								"SELECT COUNT(*) FROM legado_v1.tb_prato_ingrediente",
								Integer.class))
				.isOne();
		assertThat(
						banco.queryForObject(
								"SELECT COUNT(*) FROM legado_v1.tb_prato_alergeno", Integer.class))
				.isOne();
		assertThat(
						banco.queryForObject(
								"SELECT COUNT(*) FROM legado_v1.tb_prato_cardapio", Integer.class))
				.isOne();
		assertThat(
						banco.queryForObject(
								"SELECT COUNT(*) FROM tb_ingrediente_alergeno", Integer.class))
				.isZero();
	}

	@Test
	void devePreservarAV1QuandoHouverEmailDuplicadoEntrePerfis() {
		aplicarV1();
		inserirNutricionistaDaV1();
		banco.execute(
				"""
				INSERT INTO tb_usuario_ti (nome, email, login, password_hash)
				VALUES ('TI', 'nutri@example.test', 'ti', 'outro-hash')
				""");

		verificarFalhaDaMigracao("e-mails repetidos entre perfis");
		assertThat(banco.queryForObject("SELECT COUNT(*) FROM tb_usuario_ti", Integer.class))
				.isOne();
	}

	@Test
	void devePreservarAV1QuandoHouverDatasDeCardapioDuplicadas() {
		aplicarV1();
		inserirNutricionistaDaV1();
		banco.execute(
				"""
				INSERT INTO tb_cardapio (nutricionista, data, "metaTetoCusto", "quantidadeRefeicoes")
				SELECT id_usuario_nutricionista, DATE '2026-12-15', 8.91, 500
				FROM tb_usuario_nutricionista CROSS JOIN GENERATE_SERIES(1, 2)
				""");

		verificarFalhaDaMigracao("datas de cardápio repetidas");
		assertThat(banco.queryForObject("SELECT COUNT(*) FROM tb_cardapio", Integer.class))
				.isEqualTo(2);
	}

	private void aplicarV1() {
		assertThat(flyway().target("1").load().migrate().migrationsExecuted).isOne();
	}

	private void inserirCardapioEColaborador() {
		banco.execute(
				"""
				INSERT INTO tb_usuario (nome, email, senha_hash) VALUES
					('Nutri', 'nutri@example.test', 'hash-teste'),
					('Colaborador', 'colaborador@example.test', 'hash-teste');
				INSERT INTO tb_nutricionista VALUES (1, 'N001', 'CRN001');
				INSERT INTO tb_colaborador VALUES (2, 'C001');
				INSERT INTO tb_cardapio (id_nutricionista, data) VALUES (1, DATE '2026-12-15');
				""");
	}

	private void inserirNutricionistaDaV1() {
		banco.execute(
				"""
				INSERT INTO tb_usuario_nutricionista (nome, email, login, password_hash, matricula, crn)
				VALUES ('Nutri', 'nutri@example.test', 'nutri', 'hash-nutri', 'N001', 'CRN001')
				""");
	}

	private void verificarFalhaDaMigracao(String mensagem) {
		assertThatThrownBy(() -> flyway().load().migrate())
				.isInstanceOf(FlywayException.class)
				.hasMessageContaining(mensagem);
		assertThat(banco.queryForObject("SELECT to_regnamespace('legado_v1')::text", String.class))
				.isNull();
		assertThat(
						banco.queryForObject(
								"SELECT to_regclass('public.tb_usuario')::text", String.class))
				.isNull();
		assertThat(
						banco.queryForList(
								"SELECT version FROM flyway_schema_history WHERE success",
								String.class))
				.containsExactly("1");
	}

	private void verificarErro(String sql, String estado) {
		assertThatThrownBy(() -> banco.execute(sql))
				.isInstanceOfSatisfying(
						DataAccessException.class,
						erro ->
								assertThat(erro.getMostSpecificCause())
										.isInstanceOfSatisfying(
												SQLException.class,
												causa ->
														assertThat(causa.getSQLState())
																.isEqualTo(estado)));
	}

	private FluentConfiguration flyway() {
		return Flyway.configure().dataSource(dados);
	}

	private static DriverManagerDataSource dadosDe(String url) {
		return new DriverManagerDataSource(url, POSTGRES.getUsername(), POSTGRES.getPassword());
	}
}
