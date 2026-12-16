package br.edu.ufape.atividadesfisicas.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.edu.ufape.atividadesfisicas.dto.MensagemErro;

@RestControllerAdvice
public class TratadorDeErros {

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<MensagemErro> tratarValidacao(MethodArgumentNotValidException excecao) {
		Map<String, String> campos = new LinkedHashMap<>();
		for (FieldError erro : excecao.getBindingResult().getFieldErrors()) {
			campos.putIfAbsent(erro.getField(), erro.getDefaultMessage());
		}
		return ResponseEntity.badRequest().body(new MensagemErro("Verifique os campos informados.", campos));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<MensagemErro> tratarCorpoInvalido(HttpMessageNotReadableException excecao) {
		return ResponseEntity.badRequest().body(new MensagemErro("Os dados enviados são inválidos."));
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<MensagemErro> tratarFalhaDeLogin(AuthenticationException excecao) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new MensagemErro("E-mail ou senha inválidos."));
	}

	@ExceptionHandler(EmailJaCadastradoException.class)
	public ResponseEntity<MensagemErro> tratarEmailJaCadastrado(EmailJaCadastradoException excecao) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new MensagemErro(excecao.getMessage()));
	}

	@ExceptionHandler(RecursoNaoEncontradoException.class)
	public ResponseEntity<MensagemErro> tratarNaoEncontrado(RecursoNaoEncontradoException excecao) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new MensagemErro(excecao.getMessage()));
	}

	@ExceptionHandler(OperacaoNaoPermitidaException.class)
	public ResponseEntity<MensagemErro> tratarOperacaoNaoPermitida(OperacaoNaoPermitidaException excecao) {
		return ResponseEntity.badRequest().body(new MensagemErro(excecao.getMessage()));
	}
}
