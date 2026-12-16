package br.edu.ufape.atividadesfisicas.dto;

public record LoginResponse(String token, String tipo, long expiraEmMs, UsuarioResponse usuario) {
}
