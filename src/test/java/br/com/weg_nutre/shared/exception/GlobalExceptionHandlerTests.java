package br.com.weg_nutre.shared.exception;

import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.weg_nutre.avaliacao.exception.AvaliacaoAntecipadaException;
import br.com.weg_nutre.avaliacao.exception.AvaliacaoCardapioNaoAprovadoException;
import br.com.weg_nutre.avaliacao.exception.AvaliacaoImutavelException;
import br.com.weg_nutre.avaliacao.exception.AvaliacaoJaEnviadaException;
import br.com.weg_nutre.cardapio.exception.CardapioAprovadoException;
import br.com.weg_nutre.cardapio.exception.CardapioEmFimDeSemanaException;
import br.com.weg_nutre.cardapio.exception.CardapioIncompletoException;
import br.com.weg_nutre.cardapio.exception.CardapioJaExistenteException;
import br.com.weg_nutre.cardapio.exception.CardapioNaoProntoException;
import br.com.weg_nutre.cardapio.exception.CategoriaIncompativelComPosicaoException;
import br.com.weg_nutre.cardapio.exception.RevisaoCardapioDesatualizadaException;
import br.com.weg_nutre.ingrediente.exception.IngredienteEmUsoException;
import br.com.weg_nutre.prato.exception.UnidadesIncompativeisException;
import br.com.weg_nutre.producao.exception.PorcoesSubstituicaoAusentesException;
import br.com.weg_nutre.registrooperacional.exception.FechamentoImutavelException;
import br.com.weg_nutre.registrooperacional.exception.FechamentoJaConfirmadoException;
import br.com.weg_nutre.registrooperacional.exception.FechamentoSemCardapioAprovadoException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

class GlobalExceptionHandlerTests {

	private final MockMvc mvc =
			MockMvcBuilders.standaloneSetup(new ControladorTeste())
					.setControllerAdvice(new GlobalExceptionHandler())
					.build();

	@Test
	void retornaCamposInvalidos() throws Exception {
		mvc.perform(post("/teste").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.campos.nome").value("Informe o nome."));
	}

	@Test
	void rejeitaJsonMalformado() throws Exception {
		mvc.perform(post("/teste").contentType(MediaType.APPLICATION_JSON).content("{"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erro").value("Dados inválidos"));
	}

	@Test
	void retornaRecursoNaoEncontrado() throws Exception {
		mvc.perform(get("/ausente"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.mensagem").value("Prato com ID 7 não encontrado."));
	}

	@Test
	void retornaConflito() throws Exception {
		mvc.perform(get("/conflito"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.mensagem").value("Já existe um cardápio para esta data."));
	}

	@ParameterizedTest
	@MethodSource("violacoes")
	void trataViolacaoDeDominio(int codigo, RuntimeException excecao) throws Exception {
		String erro = codigo == 409 ? "Conflito" : "Violação de regra de negócio";
		mvc.perform(get("/regra").requestAttr("excecao", excecao))
				.andExpect(status().is(codigo))
				.andExpect(jsonPath("$.status").value(codigo))
				.andExpect(jsonPath("$.erro").value(erro))
				.andExpect(jsonPath("$.mensagem").isNotEmpty())
				.andExpect(jsonPath("$.mensagem").value(excecao.getMessage()))
				.andExpect(jsonPath("$.campos").isEmpty());
	}

	static Stream<Arguments> violacoes() {
		return Stream.of(
				arguments(
						422,
						new RegraDeNegocioException(
								"A quantidade de referência deve ser maior que zero.")),
				arguments(409, new IngredienteEmUsoException()),
				arguments(422, new UnidadesIncompativeisException()),
				arguments(409, new CardapioJaExistenteException()),
				arguments(422, new CardapioEmFimDeSemanaException()),
				arguments(422, new CategoriaIncompativelComPosicaoException()),
				arguments(422, new CardapioIncompletoException()),
				arguments(422, new CardapioNaoProntoException()),
				arguments(422, new CardapioAprovadoException()),
				arguments(409, new RevisaoCardapioDesatualizadaException()),
				arguments(422, new PorcoesSubstituicaoAusentesException()),
				arguments(422, new FechamentoSemCardapioAprovadoException()),
				arguments(409, new FechamentoJaConfirmadoException()),
				arguments(422, new FechamentoImutavelException()),
				arguments(422, new AvaliacaoAntecipadaException()),
				arguments(422, new AvaliacaoCardapioNaoAprovadoException()),
				arguments(409, new AvaliacaoJaEnviadaException()),
				arguments(422, new AvaliacaoImutavelException()));
	}

	@Test
	void informaPosicoesFaltantesDoCardapio() throws Exception {
		var excecao = new CardapioIncompletoException(List.of("SALADA_2", "OVO"));
		mvc.perform(get("/regra").requestAttr("excecao", excecao))
				.andExpect(status().is(422))
				.andExpect(
						jsonPath("$.mensagem")
								.value(
										"Preencha as posições obrigatórias do cardápio: SALADA_2, OVO."));
	}

	@ParameterizedTest
	@CsvSource({
		"401,Não autenticado",
		"403,Acesso negado",
		"404,Recurso não encontrado",
		"409,Conflito",
		"422,Violação de regra de negócio"
	})
	void preservaCategoriaDosErrosHttpDoSpring(int codigo, String erro) throws Exception {
		mvc.perform(get("/acesso/{codigo}", codigo))
				.andExpect(status().is(codigo))
				.andExpect(jsonPath("$.erro").value(erro))
				.andExpect(jsonPath("$.status").value(codigo));
	}

	@Test
	void ocultaDetalhesDeErrosInesperados() throws Exception {
		mvc.perform(get("/falha"))
				.andExpect(status().isInternalServerError())
				.andExpect(
						content()
								.json(
										"""
						{
							"status": 500,
							"erro": "Erro interno",
							"mensagem": "Ocorreu um erro inesperado.",
							"campos": {}
						}
						""",
										JsonCompareMode.STRICT));
	}

	@Test
	void preservaStatusDeMetodoNaoPermitido() throws Exception {
		mvc.perform(get("/teste"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405));
	}

	record Entrada(@NotBlank(message = "Informe o nome.") String nome) {}

	@RestController
	static class ControladorTeste {

		@PostMapping("/teste")
		String validar(@Valid @RequestBody Entrada entrada) {
			return entrada.nome();
		}

		@GetMapping("/ausente")
		void buscar() {
			throw new RecursoNaoEncontradoException("Prato", 7L);
		}

		@GetMapping("/conflito")
		void criar() {
			throw new ConflitoException("Já existe um cardápio para esta data.");
		}

		@GetMapping("/regra")
		void validarRegra(@RequestAttribute("excecao") RuntimeException excecao) {
			throw excecao;
		}

		@GetMapping("/acesso/{codigo}")
		void acessar(@PathVariable("codigo") int codigo) {
			throw new ResponseStatusException(HttpStatusCode.valueOf(codigo));
		}

		@GetMapping("/falha")
		void falhar() {
			throw new IllegalStateException("Detalhes internos");
		}
	}
}
