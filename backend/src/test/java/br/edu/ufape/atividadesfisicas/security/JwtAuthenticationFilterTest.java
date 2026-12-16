package br.edu.ufape.atividadesfisicas.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;

import io.jsonwebtoken.MalformedJwtException;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

	@Mock
	private JwtService jwtService;

	@Mock
	private UsuarioDetailsService usuarioDetailsService;

	@InjectMocks
	private JwtAuthenticationFilter filtro;

	@AfterEach
	void limparContexto() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void requisicaoComTokenValidoAutenticaOUsuarioComOSeuPapel() throws Exception {
		Usuario admin = new Usuario("Ana", "ana@email.com", "hash", Papel.ADMIN);
		when(jwtService.extrairEmail("token-valido")).thenReturn("ana@email.com");
		when(usuarioDetailsService.loadUserByUsername("ana@email.com")).thenReturn(admin);
		when(jwtService.tokenValido("token-valido", admin)).thenReturn(true);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("Authorization", "Bearer token-valido");
		MockFilterChain chain = new MockFilterChain();

		filtro.doFilter(request, new MockHttpServletResponse(), chain);

		Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
		assertNotNull(autenticacao);
		assertEquals(admin, autenticacao.getPrincipal());
		assertTrue(autenticacao.getAuthorities().stream().anyMatch(papel -> papel.getAuthority().equals("ROLE_ADMIN")));
		assertNotNull(chain.getRequest());
	}

	@Test
	void requisicaoSemTokenSegueSemAutenticacao() throws Exception {
		MockFilterChain chain = new MockFilterChain();

		filtro.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);

		assertNull(SecurityContextHolder.getContext().getAuthentication());
		assertNotNull(chain.getRequest());
		verifyNoInteractions(jwtService, usuarioDetailsService);
	}

	@Test
	void requisicaoComTokenInvalidoSegueSemAutenticacao() throws Exception {
		when(jwtService.extrairEmail("token-invalido")).thenThrow(new MalformedJwtException("token inválido"));
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("Authorization", "Bearer token-invalido");
		MockFilterChain chain = new MockFilterChain();

		filtro.doFilter(request, new MockHttpServletResponse(), chain);

		assertNull(SecurityContextHolder.getContext().getAuthentication());
		assertNotNull(chain.getRequest());
		verifyNoInteractions(usuarioDetailsService);
	}
}
