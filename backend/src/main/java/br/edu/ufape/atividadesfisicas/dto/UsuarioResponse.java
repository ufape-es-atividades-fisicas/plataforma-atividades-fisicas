package br.edu.ufape.atividadesfisicas.dto;

import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;

public record UsuarioResponse(Long id, String nome, String email, Papel papel) {

	public static UsuarioResponse de(Usuario usuario) {
		return new UsuarioResponse(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPapel());
	}
}
