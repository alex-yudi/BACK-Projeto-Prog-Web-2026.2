package br.edu.ufersa.pw.bairro.localizacao;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// Resposta de https://photon.komoot.io/api (GeoJSON). A coordenada vem como [longitude, latitude].
@JsonIgnoreProperties(ignoreUnknown = true)
record PhotonResposta(List<Feicao> features) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Feicao(Geometria geometry, Propriedades properties) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Geometria(List<Double> coordinates) {
    }

    // type: "street" para a rua inteira, "house" para um endereco com numero ou um ponto comercial.
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Propriedades(String name, String street, String housenumber, String city, String type) {
    }
}
