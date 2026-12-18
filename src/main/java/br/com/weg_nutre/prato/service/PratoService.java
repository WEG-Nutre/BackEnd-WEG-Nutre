package br.com.weg_nutre.prato.service;

import br.com.weg_nutre.ingrediente.entity.Ingrediente;
import br.com.weg_nutre.ingrediente.enums.Alergeno;
import br.com.weg_nutre.prato.dto.response.IngredientePratoResponse;
import br.com.weg_nutre.prato.dto.response.PratoDetalheResponse;
import br.com.weg_nutre.prato.dto.response.PratoListagemResponse;
import br.com.weg_nutre.prato.entity.Prato;
import br.com.weg_nutre.prato.entity.PratoIngrediente;
import br.com.weg_nutre.prato.enums.CategoriaPrato;
import br.com.weg_nutre.prato.repository.PratoRepository;
import br.com.weg_nutre.shared.exception.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PratoService {

	private static final int ESCALA_CUSTO = 4;

	private final PratoRepository repository;

	public PratoService(PratoRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public Page<PratoListagemResponse> buscar(
			String nome, CategoriaPrato categoria, Pageable pageable) {

		String filtroNome = nome == null ? "" : nome.trim();

		String filtroCategoria = categoria == null ? null : categoria.name();

		return repository
				.buscarPorNomeECategoria(filtroNome, filtroCategoria, pageable)
				.map(this::paraListagem);
	}

	@Transactional(readOnly = true)
	public PratoDetalheResponse buscarPorId(Long id) {

		Prato prato =
				repository
						.buscarDetalhePorId(id)
						.orElseThrow(() -> new RecursoNaoEncontradoException("Prato", id));

		List<IngredientePratoResponse> ingredientes =
				prato.getIngredientes().stream().map(this::paraIngrediente).toList();

		Set<Alergeno> alergenos =
				ingredientes.stream()
						.flatMap(item -> item.alergenos().stream())
						.collect(Collectors.toSet());

		BigDecimal custoTotal =
				ingredientes.isEmpty()
						? null
						: ingredientes.stream()
								.map(IngredientePratoResponse::custoPorPorcao)
								.reduce(BigDecimal.ZERO, BigDecimal::add);

		return new PratoDetalheResponse(
				prato.getId(),
				prato.getNome(),
				prato.getDescricao(),
				prato.getPorcaoGramas(),
				prato.getCalorias(),
				prato.getProteinas(),
				prato.getGorduras(),
				prato.getCarboidratos(),
				prato.isContemAcucar(),
				prato.getModoDePreparo(),
				prato.getFotoUrl(),
				prato.getCategoria(),
				ingredientes,
				alergenos,
				custoTotal);
	}

	private PratoListagemResponse paraListagem(Prato prato) {

		return new PratoListagemResponse(
				prato.getId(), prato.getNome(), prato.getCategoria(), prato.getPorcaoGramas());
	}

	private IngredientePratoResponse paraIngrediente(PratoIngrediente item) {

		Ingrediente ingrediente = item.getIngrediente();

		BigDecimal quantidadeReferencia =
				ConversorUnidadeMedida.converter(
						item.getQuantidadePorPorcao(),
						item.getUnidadeUsada(),
						ingrediente.getUnidadeReferencia());

		BigDecimal custo =
				ingrediente
						.getPrecoReferencia()
						.multiply(quantidadeReferencia)
						.divide(
								ingrediente.getQuantidadeReferencia(),
								ESCALA_CUSTO,
								RoundingMode.HALF_UP);

		return new IngredientePratoResponse(
				ingrediente.getId(),
				ingrediente.getNome(),
				item.getQuantidadePorPorcao(),
				item.getUnidadeUsada(),
				custo,
				Set.copyOf(ingrediente.getAlergenos()));
	}
}
