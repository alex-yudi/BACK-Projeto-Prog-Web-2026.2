package br.edu.ufersa.pw.bairro.usuario.dto;

// Nunca inclui a senha - é o que substitui devolver a entidade Usuario direto.
// bairro, cidade e uf vem do CEP; podem ser nulos em contas criadas antes da geolocalizacao.
public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String cep,
        String numero,
        String bairro,
        String cidade,
        String uf
) { }
