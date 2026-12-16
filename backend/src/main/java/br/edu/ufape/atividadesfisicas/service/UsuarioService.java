package br.edu.ufape.atividadesfisicas.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ufape.atividadesfisicas.dto.UsuarioResponse;
import br.edu.ufape.atividadesfisicas.exception.OperacaoNaoPermitidaException;
import br.edu.ufape.atividadesfisicas.exception.RecursoNaoEncontradoException;
import br.edu.ufape.atividadesfisicas.model.Papel;
import br.edu.ufape.atividadesfisicas.model.Usuario;
import br.edu.ufape.atividadesfisicas.repository.UsuarioRepository;

@Service
public class UsuarioService {

	private final UsuarioRepository usuarioRepository;

	public UsuarioService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	@Transactional(readOnly = true)
	public List<UsuarioResponse> listar() {
		return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
	}

	@Transactional
	public UsuarioResponse alterarPapel(Long id, Papel papel, String emailDoAdmin) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
		if (usuario.getEmail().equals(emailDoAdmin)) {
			throw new OperacaoNaoPermitidaException("Você não pode alterar o seu próprio papel.");
		}
		usuario.setPapel(papel);
		return UsuarioResponse.de(usuarioRepository.save(usuario));
	}
}
