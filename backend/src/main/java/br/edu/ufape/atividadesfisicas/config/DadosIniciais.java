package br.edu.ufape.atividadesfisicas.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.repository.UsuarioRepository;

@Component
public class DadosIniciais implements ApplicationRunner {

	private final UsuarioRepository usuarioRepository;
	private final PasswordEncoder passwordEncoder;
	private final String nome;
	private final String email;
	private final String senha;

	public DadosIniciais(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
			@Value("${app.admin.nome}") String nome, @Value("${app.admin.email}") String email,
			@Value("${app.admin.senha}") String senha) {
		this.usuarioRepository = usuarioRepository;
		this.passwordEncoder = passwordEncoder;
		this.nome = nome;
		this.email = email;
		this.senha = senha;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (!usuarioRepository.existsByEmail(email)) {
			usuarioRepository.save(new Usuario(nome, email, passwordEncoder.encode(senha), Papel.ADMIN));
		}
	}
}
