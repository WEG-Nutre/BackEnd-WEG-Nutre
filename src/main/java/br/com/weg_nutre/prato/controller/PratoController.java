package br.com.weg_nutre.prato.controller;

import br.com.weg_nutre.prato.entity.Prato;
import br.com.weg_nutre.prato.service.PratoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pratos")
public class PratoController {

	@Autowired private PratoService service;

	public PratoController(PratoService service) {
		this.service = service;
	}

	@GetMapping
	public Page<Prato> buscar(
			@RequestParam String nome,
			@RequestParam(defaultValue = "0") int pagina,
			@RequestParam(defaultValue = "10") int tamanho) {

		Pageable pageable = PageRequest.of(pagina, tamanho);

		return service.buscar(nome, pageable);
	}

	@GetMapping("/{id}")
	public Prato buscarPorId(@PathVariable Long id) {
		return service.buscarPorId(id);
	}
}
