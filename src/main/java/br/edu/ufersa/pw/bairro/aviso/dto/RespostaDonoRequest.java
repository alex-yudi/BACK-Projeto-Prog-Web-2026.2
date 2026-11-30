package br.edu.ufersa.pw.bairro.aviso.dto;

import jakarta.validation.constraints.NotNull;

// PUT /api/v1/negocios/{negocioId}/avisos/{avisoId}/resposta-dono
public record RespostaDonoRequest(
        @NotNull(message = "A resposta é obrigatória!")
        RespostaDono resposta
) {
}
