package br.com.weg_nutre.shared.validation;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

public final class ErrosValidacao {

	private final Map<String, Set<String>> mensagens = new LinkedHashMap<>();

	private ErrosValidacao() {}

	public static Map<String, String> extrair(Exception ex) {
		var erros = new ErrosValidacao();
		if (ex instanceof MethodArgumentNotValidException corpo) {
			corpo.getAllErrors().forEach(erro -> erros.adicionar("geral", null, erro));
		} else if (ex instanceof HandlerMethodValidationException metodo) {
			for (var resultado : metodo.getParameterValidationResults()) {
				String nome = nomeParametro(resultado.getMethodParameter());
				for (var erro : resultado.getResolvableErrors()) {
					erros.adicionar(nome, resultado.getContainerIndex(), erro);
				}
			}
			metodo.getCrossParameterValidationResults()
					.forEach(erro -> erros.adicionar("geral", null, erro));
		}
		Map<String, String> campos = new LinkedHashMap<>();
		erros.mensagens.forEach((campo, textos) -> campos.put(campo, String.join(" ", textos)));
		return campos;
	}

	private void adicionar(String nome, Integer indice, MessageSourceResolvable erro) {
		String mensagem = erro.getDefaultMessage();
		if (mensagem == null || mensagem.isBlank()) {
			return;
		}
		String campo = indice == null ? nome : nome + "[" + indice + "]";
		if (erro instanceof FieldError detalhe) {
			if (detalhe.isBindingFailure()) {
				return;
			}
			campo = indice == null ? detalhe.getField() : campo + "." + detalhe.getField();
		}
		mensagens.computeIfAbsent(campo, chave -> new LinkedHashSet<>()).add(mensagem);
	}

	private static String nomeParametro(MethodParameter parametro) {
		RequestParam consulta = parametro.getParameterAnnotation(RequestParam.class);
		if (consulta != null && !consulta.name().isBlank()) {
			return consulta.name();
		}
		PathVariable caminho = parametro.getParameterAnnotation(PathVariable.class);
		if (caminho != null && !caminho.name().isBlank()) {
			return caminho.name();
		}
		String nome = parametro.getParameterName();
		return nome == null ? "parametro" + parametro.getParameterIndex() : nome;
	}
}
