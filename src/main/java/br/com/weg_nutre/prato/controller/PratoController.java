package br.com.weg_nutre.prato.controller;

import br.com.weg_nutre.prato.dto.response.PratoDetalheResponse;
import br.com.weg_nutre.prato.dto.response.PratoListagemResponse;
import br.com.weg_nutre.prato.enums.CategoriaPrato;
import br.com.weg_nutre.prato.service.PratoService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pratos")
public class PratoController {

	private final PratoService service;

	public PratoController(PratoService service) {
		this.service = service;
	}

	@GetMapping
	public Page<PratoListagemResponse> buscar(
			@RequestParam(required = false)
					@Size(max = 150, message = "Use até 150 caracteres no nome.")
					String nome,
			@RequestParam(required = false) CategoriaPrato categoria,
			@RequestParam(defaultValue = "0")
					@Min(value = 0, message = "A página deve ser zero ou maior.")
					int pagina,
			@RequestParam(defaultValue = "10")
					@Min(value = 1, message = "O tamanho deve ser maior que zero.")
					@Max(value = 100, message = "Consulte até 100 pratos por página.")
					int tamanho) {

		Pageable pageable = PageRequest.of(pagina, tamanho);

		return service.buscar(nome, categoria, pageable);
	}

	@GetMapping("/{id}")
	public PratoDetalheResponse buscarPorId(
			@PathVariable @Min(value = 1, message = "Informe um identificador positivo.") Long id) {

		return service.buscarPorId(id);
	}
}
