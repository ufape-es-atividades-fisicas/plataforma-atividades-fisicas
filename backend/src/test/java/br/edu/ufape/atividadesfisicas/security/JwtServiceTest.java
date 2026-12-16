package br.edu.ufape.atividadesfisicas.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;

class JwtServiceTest {

	private static final String SEGREDO = "gUa9H6k95zgc8Z3VSVzLWj/yDR0MrUNfXGgD+7LtO3s=";
	private static final String OUTRO_SEGREDO = "c2VncmVkby1kZS10ZXN0ZS1jb20tbWFpcy1kZS0zMi1ieXRlcw==";

	private final JwtService jwtService = new JwtService(SEGREDO, 3_600_000);

	private Usuario usuario(String email) {
		return new Usuario("Maria", email, "hash", Papel.USER);
	}

	@Test
	void gerarTokenGuardaOEmailDoUsuarioComoSubject() {
		String token = jwtService.gerarToken(usuario("maria@email.com"));

		assertEquals("maria@email.com", jwtService.extrairEmail(token));
	}

	@Test
	void tokenGeradoEhValidoParaOProprioUsuario() {
		Usuario maria = usuario("maria@email.com");
		String token = jwtService.gerarToken(maria);

		assertTrue(jwtService.tokenValido(token, maria));
	}

	@Test
	void tokenNaoEhValidoParaOutroUsuario() {
		String token = jwtService.gerarToken(usuario("maria@email.com"));

		assertFalse(jwtService.tokenValido(token, usuario("joao@email.com")));
	}

	@Test
	void tokenAdulteradoEhRejeitado() {
		Usuario maria = usuario("maria@email.com");
		String token = jwtService.gerarToken(maria) + "adulterado";

		assertFalse(jwtService.tokenValido(token, maria));
	}

	@Test
	void tokenExpiradoEhRejeitado() {
		Usuario maria = usuario("maria@email.com");
		JwtService jwtServiceExpirado = new JwtService(SEGREDO, -1_000);
		String token = jwtServiceExpirado.gerarToken(maria);

		assertFalse(jwtService.tokenValido(token, maria));
	}

	@Test
	void tokenAssinadoComOutraChaveEhRejeitado() {
		Usuario maria = usuario("maria@email.com");
		String token = new JwtService(OUTRO_SEGREDO, 3_600_000).gerarToken(maria);

		assertFalse(jwtService.tokenValido(token, maria));
	}
}
