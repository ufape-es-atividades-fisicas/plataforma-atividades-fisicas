package br.edu.ufape.atividadesfisicas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.ufape.atividadesfisicas.dto.CadastroRequest;
import br.edu.ufape.atividadesfisicas.dto.LoginRequest;
import br.edu.ufape.atividadesfisicas.dto.LoginResponse;
import br.edu.ufape.atividadesfisicas.dto.UsuarioResponse;
import br.edu.ufape.atividadesfisicas.exception.EmailJaCadastradoException;
import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.repository.UsuarioRepository;
import br.edu.ufape.atividadesfisicas.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private AuthenticationManager authenticationManager;

	@Mock
	private JwtService jwtService;

	@InjectMocks
	private AuthService authService;

	@Test
	void cadastrarSalvaOUsuarioComSenhaCriptografadaEPapelUser() {
		when(usuarioRepository.existsByEmail("joao@email.com")).thenReturn(false);
		when(passwordEncoder.encode("senha123")).thenReturn("senha-criptografada");
		when(usuarioRepository.save(any(Usuario.class))).thenAnswer(chamada -> chamada.getArgument(0));

		UsuarioResponse resposta = authService.cadastrar(new CadastroRequest(" João ", "Joao@Email.com ", "senha123"));

		ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarioRepository).save(salvo.capture());
		assertEquals("senha-criptografada", salvo.getValue().getPassword());
		assertNotEquals("senha123", salvo.getValue().getPassword());
		assertEquals(Papel.USER, salvo.getValue().getPapel());
		assertEquals("joao@email.com", resposta.email());
		assertEquals("João", resposta.nome());
	}

	@Test
	void cadastrarComEmailJaUsadoLancaExcecaoENaoSalva() {
		when(usuarioRepository.existsByEmail("maria@email.com")).thenReturn(true);

		assertThrows(EmailJaCadastradoException.class,
				() -> authService.cadastrar(new CadastroRequest("Maria", "maria@email.com", "senha123")));
		verify(usuarioRepository, never()).save(any(Usuario.class));
	}

	@Test
	void loginComCredenciaisValidasRetornaOTokenEOsDadosDoUsuario() {
		Usuario maria = new Usuario("Maria", "maria@email.com", "hash", Papel.USER);
		when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
				.thenReturn(new UsernamePasswordAuthenticationToken(maria, null, maria.getAuthorities()));
		when(jwtService.gerarToken(maria)).thenReturn("token-jwt");
		when(jwtService.getExpiracaoMs()).thenReturn(3_600_000L);

		LoginResponse resposta = authService.login(new LoginRequest("Maria@Email.com", "senha123"));

		assertEquals("token-jwt", resposta.token());
		assertEquals("Bearer", resposta.tipo());
		assertEquals(3_600_000L, resposta.expiraEmMs());
		assertEquals("maria@email.com", resposta.usuario().email());
		assertEquals(Papel.USER, resposta.usuario().papel());
	}

	@Test
	void loginComSenhaIncorretaLancaBadCredentialsENaoGeraToken() {
		when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
				.thenThrow(new BadCredentialsException("Credenciais inválidas"));

		assertThrows(BadCredentialsException.class,
				() -> authService.login(new LoginRequest("maria@email.com", "errada")));
		verify(jwtService, never()).gerarToken(any(Usuario.class));
	}
}
