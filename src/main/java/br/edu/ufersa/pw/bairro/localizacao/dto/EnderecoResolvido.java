package br.edu.ufersa.pw.bairro.localizacao.dto;

// Endereco montado a partir do CEP (ViaCEP) com a coordenada da rua (Photon).
// coordenadaAproximada = true quando a rua nao foi achada e a coordenada e o centro da cidade:
// o front deve pedir para a pessoa arrastar o pino ate o local certo.
public record EnderecoResolvido(
        String cep,
        String logradouro,
        String bairro,
        String cidade,
        String uf,
        Double latitude,
        Double longitude,
        boolean coordenadaAproximada
) {
}
