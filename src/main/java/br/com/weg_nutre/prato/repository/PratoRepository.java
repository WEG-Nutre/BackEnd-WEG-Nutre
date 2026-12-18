package br.com.weg_nutre.prato.repository;

import br.com.weg_nutre.prato.entity.Prato;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PratoRepository extends JpaRepository<Prato, Long> {

	@Query(
			value =
					"""
			SELECT p.*
			FROM public.tb_prato p
			WHERE (:nome IS NULL OR :nome = '' OR
				unaccent(lower(p.nome))
				LIKE unaccent(lower(CONCAT('%', :nome, '%'))))
			AND (
				CAST(:categoria AS text) IS NULL
				OR CAST(p.categoria AS text) = CAST(:categoria AS text)
			)
			ORDER BY p.nome ASC, p.id_prato ASC
			""",
			countQuery =
					"""
			SELECT COUNT(*)
			FROM public.tb_prato p
			WHERE (:nome IS NULL OR :nome = '' OR
				unaccent(lower(p.nome))
				LIKE unaccent(lower(CONCAT('%', :nome, '%'))))
			AND (
				CAST(:categoria AS text) IS NULL
				OR CAST(p.categoria AS text) = CAST(:categoria AS text)
			)
			""",
			nativeQuery = true)
	Page<Prato> buscarPorNomeECategoria(
			@Param("nome") String nome, @Param("categoria") String categoria, Pageable pageable);

	@EntityGraph(
			attributePaths = {
				"ingredientes",
				"ingredientes.ingrediente",
				"ingredientes.ingrediente.alergenos"
			})
	@Query("SELECT DISTINCT p FROM Prato p WHERE p.id = :id")
	Optional<Prato> buscarDetalhePorId(@Param("id") Long id);
}
