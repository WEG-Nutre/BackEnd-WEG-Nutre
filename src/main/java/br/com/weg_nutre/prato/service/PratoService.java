package br.com.weg_nutre.prato.service;

import br.com.weg_nutre.prato.entity.Prato;
import br.com.weg_nutre.prato.repository.PratoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class PratoService {

	@Autowired private PratoRepository repository;

	public PratoService(PratoRepository repository) {
		this.repository = repository;
	}

	public Page<Prato> buscar(String nome, Pageable pageable) {
		return repository.findByNomeContainingIgnoreCase(nome, pageable);
	}

	public Prato buscarPorId(Long id) {
		return repository
				.findById(id)
				.orElseThrow(() -> new RuntimeException("Prato não encontrado"));
	}
}
