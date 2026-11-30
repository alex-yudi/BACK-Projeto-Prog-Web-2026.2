package br.edu.ufersa.pw.bairro.localizacao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// Resposta de https://viacep.com.br/ws/{cep}/json/. CEP inexistente volta {"erro": "true"}.
@JsonIgnoreProperties(ignoreUnknown = true)
record ViaCepResposta(
        String cep,
        String logradouro,
        String bairro,
        String localidade,
        String uf,
        String erro
) {
}
