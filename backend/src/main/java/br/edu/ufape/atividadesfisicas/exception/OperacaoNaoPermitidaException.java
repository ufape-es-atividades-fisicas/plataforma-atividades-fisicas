package br.edu.ufape.atividadesfisicas.exception;

public class OperacaoNaoPermitidaException extends RuntimeException {

	public OperacaoNaoPermitidaException(String mensagem) {
		super(mensagem);
	}
}
