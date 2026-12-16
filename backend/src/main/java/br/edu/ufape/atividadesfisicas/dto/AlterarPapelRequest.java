package br.edu.ufape.atividadesfisicas.dto;

import br.edu.ufape.atividadesfisicas.model.Papel;

import jakarta.validation.constraints.NotNull;

public record AlterarPapelRequest(
		@NotNull(message = "Informe o papel: ADMIN ou USER.")
		Papel papel) {
}
