package br.edu.ufape.atividadesfisicas.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import br.edu.ufape.atividadesfisicas.model.Usuario;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

	private final SecretKey chave;
	private final long expiracaoMs;

	public JwtService(@Value("${app.jwt.segredo}") String segredo, @Value("${app.jwt.expiracao-ms}") long expiracaoMs) {
		this.chave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(segredo));
		this.expiracaoMs = expiracaoMs;
	}

	public String gerarToken(Usuario usuario) {
		Date agora = new Date();
		return Jwts.builder()
				.subject(usuario.getEmail())
				.claim("nome", usuario.getNome())
				.claim("papel", usuario.getPapel().name())
				.issuedAt(agora)
				.expiration(new Date(agora.getTime() + expiracaoMs))
				.signWith(chave)
				.compact();
	}

	public String extrairEmail(String token) {
		return extrairClaims(token).getSubject();
	}

	public boolean tokenValido(String token, UserDetails usuario) {
		try {
			Claims claims = extrairClaims(token);
			return usuario.getUsername().equals(claims.getSubject()) && claims.getExpiration().after(new Date());
		} catch (JwtException | IllegalArgumentException excecao) {
			return false;
		}
	}

	public long getExpiracaoMs() {
		return expiracaoMs;
	}

	private Claims extrairClaims(String token) {
		return Jwts.parser()
				.verifyWith(chave)
				.build()
				.parseSignedClaims(token)
				.getPayload();
	}
}
