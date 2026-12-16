package br.edu.ufape.atividadesfisicas.security;

import java.io.IOException;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String PREFIXO = "Bearer ";

	private final JwtService jwtService;
	private final UsuarioDetailsService usuarioDetailsService;

	public JwtAuthenticationFilter(JwtService jwtService, UsuarioDetailsService usuarioDetailsService) {
		this.jwtService = jwtService;
		this.usuarioDetailsService = usuarioDetailsService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String cabecalho = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (cabecalho == null || !cabecalho.startsWith(PREFIXO)) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = cabecalho.substring(PREFIXO.length());
		try {
			String email = jwtService.extrairEmail(token);
			if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
				UserDetails usuario = usuarioDetailsService.loadUserByUsername(email);
				if (jwtService.tokenValido(token, usuario)) {
					UsernamePasswordAuthenticationToken autenticacao = new UsernamePasswordAuthenticationToken(
							usuario, null, usuario.getAuthorities());
					autenticacao.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
					SecurityContext contexto = SecurityContextHolder.createEmptyContext();
					contexto.setAuthentication(autenticacao);
					SecurityContextHolder.setContext(contexto);
				}
			}
		} catch (JwtException | UsernameNotFoundException | IllegalArgumentException excecao) {
			SecurityContextHolder.clearContext();
		}

		filterChain.doFilter(request, response);
	}
}
