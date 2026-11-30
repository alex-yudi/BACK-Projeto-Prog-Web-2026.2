package br.edu.ufersa.pw.bairro.negocio.dto;

import java.util.List;

// donoId nulo = perfil ainda nao reivindicado (negocio criado a partir de avisos da
// comunidade, sem dono vinculado)
// latitude/longitude/cidade/uf podem vir nulos em negocios cadastrados antes da geolocalizacao.
// distanciaMetros so vem preenchida quando a listagem recebe lat/lng (posicao do usuario).
// seguindo so vem no GET /negocios/{id} com token (nulo nas listagens e para visitante).
public record NegocioResponse(
        Long id,
        String nome,
        CategoriaNegocio categoria,
        String cep,
        String numero,
        String logradouro,
        String bairro,
        String cidade,
        String uf,
        String descricao,
        Double latitude,
        Double longitude,
        Long donoId,
        Integer distanciaMetros,
        List<String> catalogo,
        Boolean seguindo
) {

    public NegocioResponse {
        if (id == null) {
            throw new IllegalArgumentException("O id é obrigatório!");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório!");
        }
        if (categoria == null) {
            throw new IllegalArgumentException("A categoria é obrigatória!");
        }
        if (cep == null || cep.isBlank()) {
            throw new IllegalArgumentException("O CEP é obrigatório!");
        }
        if (numero == null || numero.isBlank()) {
            throw new IllegalArgumentException("O número é obrigatório!");
        }
        if (bairro == null || bairro.isBlank()) {
            throw new IllegalArgumentException("O bairro é obrigatório!");
        }
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("A descrição é obrigatória!");
        }
    }

    public NegocioResponse comDistancia(Integer metros) {
        return new NegocioResponse(id, nome, categoria, cep, numero, logradouro, bairro, cidade, uf, descricao,
                latitude, longitude, donoId, metros, catalogo, seguindo);
    }

    public NegocioResponse comSeguindo(Boolean valor) {
        return new NegocioResponse(id, nome, categoria, cep, numero, logradouro, bairro, cidade, uf, descricao,
                latitude, longitude, donoId, distanciaMetros, catalogo, valor);
    }
}
