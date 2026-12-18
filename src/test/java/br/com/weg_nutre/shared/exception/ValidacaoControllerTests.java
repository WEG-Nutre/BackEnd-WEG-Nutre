package br.com.weg_nutre.shared.exception;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

class ValidacaoControllerTests {

	private final MockMvc mvc =
			MockMvcBuilders.standaloneSetup(new ControladorTeste())
					.setControllerAdvice(new GlobalExceptionHandler())
					.build();

	@Test
	void devolveAsMensagensDasAnotacoesPorCampo() throws Exception {
		String esperado =
				"""
				{
				"status": 400,
				"erro": "Dados inválidos",
				"mensagem": "Verifique os dados informados.",
				"campos": {
					"nome": "Informe o nome do prato.",
					"peso": "Informe o peso da porção.",
					"itens": "Adicione pelo menos um ingrediente."
				}
				}
				""";
		mvc.perform(post("/receitas").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(content().json(esperado, JsonCompareMode.STRICT));
	}

	@Test
	void identificaOItemInvalidoNaLista() throws Exception {
		String corpo =
				"""
				{"nome":"Arroz","peso":100,"itens":[{"quantidade":1},{"quantidade":0}]}
				""";
		mvc.perform(post("/receitas").contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isBadRequest())
				.andExpect(
						jsonPath("$.campos['itens[1].quantidade']")
								.value("Use uma quantidade maior que zero."));
	}

	@Test
	void preservaAsMensagensDistintasDoMesmoCampoSemRepeticoes() throws Exception {
		mvc.perform(
						post("/contas")
								.contentType(MediaType.APPLICATION_JSON)
								.content("{\"email\":\"x\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(
						jsonPath("$.campos.email")
								.value(
										anyOf(
												equalTo(
														"Informe um e-mail válido. Use ao menos 5 caracteres."),
												equalTo(
														"Use ao menos 5 caracteres. Informe um e-mail válido."))));
	}

	@Test
	void naoExibeMensagemInternaDeConversaoDeTipo() throws Exception {
		mvc.perform(get("/filtro").param("peso", "invalido"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.peso").doesNotExist());
	}

	@Test
	void distingueErrosDeItensEmListaNoCorpoDaRequisicao() throws Exception {
		mvc.perform(
						post("/itens")
								.contentType(MediaType.APPLICATION_JSON)
								.content("[{\"quantidade\":0},{\"quantidade\":-1}]"))
				.andExpect(status().isBadRequest())
				.andExpect(
						jsonPath("$.campos['itens[0].quantidade']")
								.value("Use uma quantidade maior que zero."))
				.andExpect(
						jsonPath("$.campos['itens[1].quantidade']")
								.value("Use uma quantidade maior que zero."));
	}

	@Test
	void associaAsMensagensAosNomesPublicosDosParametros() throws Exception {
		mvc.perform(get("/receitas/0").param("limite", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.id").value("Informe um identificador positivo."))
				.andExpect(jsonPath("$.campos.limite").value("Consulte até 100 itens por vez."));
	}

	@Test
	void combinaErrosDaRotaEDoCorpo() throws Exception {
		mvc.perform(post("/receitas/0").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.id").value("Informe o código da receita."))
				.andExpect(jsonPath("$.campos.nome").value("Informe o nome do prato."));
	}

	@Test
	void aceitaReceitaValida() throws Exception {
		String corpo =
				"""
				{"nome":"Arroz","peso":100,"itens":[{"quantidade":1}]}
				""";
		mvc.perform(post("/receitas").contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isOk());
	}

	record Receita(
			@NotBlank(message = "Informe o nome do prato.") String nome,
			@NotNull(message = "Informe o peso da porção.") Integer peso,
			@NotEmpty(message = "Adicione pelo menos um ingrediente.") @Valid List<Item> itens) {}

	record Item(@Positive(message = "Use uma quantidade maior que zero.") int quantidade) {}

	record Conta(
			@Email(message = "Informe um e-mail válido.")
					@Pattern(regexp = ".+@.+", message = "Informe um e-mail válido.")
					@Size(min = 5, message = "Use ao menos {min} caracteres.")
					String email) {}

	record Filtro(Integer peso) {}

	@RestController
	static class ControladorTeste {
		@GetMapping("/filtro")
		Integer filtrar(@Valid @ModelAttribute Filtro filtro) {
			return filtro.peso();
		}

		@PostMapping("/itens")
		int salvarItens(
				@RequestBody @NotEmpty(message = "Informe os itens.") List<@Valid Item> itens) {
			return itens.size();
		}

		@PostMapping("/receitas")
		String salvar(@Valid @RequestBody Receita receita) {
			return receita.nome();
		}

		@PostMapping("/contas")
		String cadastrar(@Valid @RequestBody Conta conta) {
			return conta.email();
		}

		@PostMapping("/receitas/{id}")
		String atualizar(
				@PathVariable("id") @Positive(message = "Informe o código da receita.") long id,
				@Valid @RequestBody Receita receita) {
			return receita.nome();
		}

		@GetMapping("/receitas/{id}")
		long consultar(
				@PathVariable("id") @Positive(message = "Informe um identificador positivo.")
						long identificador,
				@RequestParam("limite")
						@Max(value = 100, message = "Consulte até {value} itens por vez.")
						int quantidade) {
			return identificador;
		}
	}
}
