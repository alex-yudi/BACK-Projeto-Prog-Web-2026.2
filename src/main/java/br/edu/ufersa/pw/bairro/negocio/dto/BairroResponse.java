package br.edu.ufersa.pw.bairro.negocio.dto;

// Bairro que tem pelo menos um negocio com coordenadas. latitude/longitude sao a media das posicoes
// dos negocios dele: servem para centralizar o mapa quando o usuario nao libera o GPS.
public record BairroResponse(
        String nome,
        String cidade,
        String uf,
        Double latitude,
        Double longitude
) {
}
