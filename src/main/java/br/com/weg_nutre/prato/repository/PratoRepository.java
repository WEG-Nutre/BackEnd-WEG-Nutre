package br.com.weg_nutre.prato.repository;

import br.com.weg_nutre.prato.entity.Prato;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PratoRepository extends JpaRepository<Prato, Long> {

	Page<Prato> findByNomeContainingIgnoreCase(String nome, Pageable pageable);
}
