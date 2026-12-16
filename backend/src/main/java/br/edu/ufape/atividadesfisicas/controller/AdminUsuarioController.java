package br.edu.ufape.atividadesfisicas.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ufape.atividadesfisicas.dto.AlterarPapelRequest;
import br.edu.ufape.atividadesfisicas.dto.UsuarioResponse;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.service.UsuarioService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUsuarioController {

	private final UsuarioService usuarioService;

	public AdminUsuarioController(UsuarioService usuarioService) {
		this.usuarioService = usuarioService;
	}

	@GetMapping
	public List<UsuarioResponse> listar() {
		return usuarioService.listar();
	}

	@PatchMapping("/{id}/papel")
	public UsuarioResponse alterarPapel(@PathVariable Long id, @Valid @RequestBody AlterarPapelRequest dados,
			@AuthenticationPrincipal Usuario admin) {
		return usuarioService.alterarPapel(id, dados.papel(), admin.getEmail());
	}
}
