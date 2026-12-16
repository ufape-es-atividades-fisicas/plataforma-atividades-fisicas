package br.edu.ufape.atividadesfisicas.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ufape.atividadesfisicas.dto.CadastroRequest;
import br.edu.ufape.atividadesfisicas.dto.LoginRequest;
import br.edu.ufape.atividadesfisicas.dto.LoginResponse;
import br.edu.ufape.atividadesfisicas.dto.UsuarioResponse;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/cadastro")
	@ResponseStatus(HttpStatus.CREATED)
	public UsuarioResponse cadastrar(@Valid @RequestBody CadastroRequest dados) {
		return authService.cadastrar(dados);
	}

	@PostMapping("/login")
	public LoginResponse login(@Valid @RequestBody LoginRequest dados) {
		return authService.login(dados);
	}

	@GetMapping("/me")
	public UsuarioResponse usuarioLogado(@AuthenticationPrincipal Usuario usuario) {
		return UsuarioResponse.de(usuario);
	}
}
