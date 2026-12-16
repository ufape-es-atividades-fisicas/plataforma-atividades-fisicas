package br.edu.ufape.atividadesfisicas.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CadastroRequest(
		@NotBlank(message = "Informe o nome.")
		@Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
		String nome,

		@NotBlank(message = "Informe o e-mail.")
		@Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Informe um e-mail válido.")
		@Size(max = 150, message = "O e-mail deve ter no máximo 150 caracteres.")
		String email,

		@NotBlank(message = "Informe a senha.")
		@Pattern(regexp = "^(?=.*\\p{L})(?=.*\\d)(?=.*[^\\p{L}\\d\\s]).{8,72}$", message = "A senha deve ter no mínimo 8 caracteres, com pelo menos uma letra, um número e um caractere especial.")
		String senha) {
}
