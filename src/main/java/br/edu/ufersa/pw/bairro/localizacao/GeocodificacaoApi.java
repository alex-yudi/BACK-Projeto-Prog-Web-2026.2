package br.edu.ufersa.pw.bairro.localizacao;

import br.edu.ufersa.pw.bairro.localizacao.dto.EnderecoResolvido;

// Contrato publico do modulo para os outros modulos (negocio e usuario).
public interface GeocodificacaoApi {

    // numero e opcional: ajuda a achar a porta quando o OpenStreetMap tem a numeracao da rua.
    // CEP inexistente ou de cidade nao atendida: OperacaoInvalidaException (422).
    // ViaCEP fora do ar: ServicoExternoIndisponivelException (503).
    EnderecoResolvido resolver(String cep, String numero);
}
