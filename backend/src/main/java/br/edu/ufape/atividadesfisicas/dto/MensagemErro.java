package br.edu.ufape.atividadesfisicas.dto;

import java.util.Map;

public record MensagemErro(String mensagem, Map<String, String> campos) {

	public MensagemErro(String mensagem) {
		this(mensagem, Map.of());
	}
}
