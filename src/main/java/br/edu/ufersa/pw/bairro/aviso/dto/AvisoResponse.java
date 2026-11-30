package br.edu.ufersa.pw.bairro.aviso.dto;

import java.time.LocalDateTime;

// votosUtil/votosNaoUtil sao a contagem agregada das Avaliacoes desse aviso - nao existe
// coluna propria pra isso, e o Response que resume o que o front precisa exibir.
// meuVoto: voto de quem esta logado (true = util, false = nao confere, null = nao votou ou visitante).
// respostaDono: nulo = o dono ainda nao revisou o aviso.
public record AvisoResponse(
        Long id,
        Long negocioId,
        Long autorId,
        CategoriaAviso categoria,
        String texto,
        LocalDateTime criadoEm,
        long votosUtil,
        long votosNaoUtil,
        String autorNome,
        String negocioNome,
        Boolean meuVoto,
        RespostaDono respostaDono
) {

    public AvisoResponse {
        if (id == null) {
            throw new IllegalArgumentException("O id é obrigatório!");
        }
        if (negocioId == null) {
            throw new IllegalArgumentException("O negocioId é obrigatório!");
        }
        if (autorId == null) {
            throw new IllegalArgumentException("O autorId é obrigatório!");
        }
        if (categoria == null) {
            throw new IllegalArgumentException("A categoria é obrigatória!");
        }
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("O texto é obrigatório!");
        }
        if (criadoEm == null) {
            throw new IllegalArgumentException("A data de criação é obrigatória!");
        }
    }
}
