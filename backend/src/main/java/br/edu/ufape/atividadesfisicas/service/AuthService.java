package br.edu.ufape.atividadesfisicas.service;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ufape.atividadesfisicas.dto.CadastroRequest;
import br.edu.ufape.atividadesfisicas.dto.LoginRequest;
import br.edu.ufape.atividadesfisicas.dto.LoginResponse;
import br.edu.ufape.atividadesfisicas.dto.UsuarioResponse;
import br.edu.ufape.atividadesfisicas.exception.EmailJaCadastradoException;
import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.repository.UsuarioRepository;
import br.edu.ufape.atividadesfisicas.security.JwtService;

@Service
public class AuthService {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtService jwtService;

	public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, JwtService jwtService) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtService = jwtService;
	}

	@Transactional
	public UsuarioResponse cadastrar(CadastroRequest dados) {
		String email = normalizarEmail(dados.email());
		if (usuarioRepository.existsByEmail(email)) {
			throw new EmailJaCadastradoException();
		}
		Usuario usuario = new Usuario(dados.nome().trim(), email, passwordEncoder.encode(dados.senha()), Papel.USER);
		return UsuarioResponse.de(usuarioRepository.save(usuario));
	}

	public LoginResponse login(LoginRequest dados) {
		Authentication autenticacao = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(normalizarEmail(dados.email()), dados.senha()));
		Usuario usuario = (Usuario) autenticacao.getPrincipal();
		String token = jwtService.gerarToken(usuario);
		return new LoginResponse(token, "Bearer", jwtService.getExpiracaoMs(), UsuarioResponse.de(usuario));
	}

	private String normalizarEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}
}
