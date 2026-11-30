package br.edu.ufersa.pw.bairro.localizacao;

import br.edu.ufersa.pw.bairro.localizacao.dto.EnderecoResolvido;
import br.edu.ufersa.pw.bairro.shared.exception.OperacaoInvalidaException;
import br.edu.ufersa.pw.bairro.shared.exception.ServicoExternoIndisponivelException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

// CEP -> endereco (ViaCEP) -> coordenada da rua (Photon, dados do OpenStreetMap).
// A precisao e da rua, nao da porta: quem cadastra o negocio confirma o pino no mapa.
// So roda ao salvar negocio/usuario ou ao consultar um CEP; nunca na listagem.
@Service
class GeocodificacaoService implements GeocodificacaoApi {

    private static final Logger log = LoggerFactory.getLogger(GeocodificacaoService.class);

    private final RestClient http;
    private final String viaCepUrl;
    private final String photonUrl;
    private final Set<String> cidadesAtendidas;
    private final double centroLatitude;
    private final double centroLongitude;
    // Chave: cep|numero. Guarda so respostas com a rua encontrada, para respeitar o uso justo dos servicos.
    private final Map<String, EnderecoResolvido> cache = new ConcurrentHashMap<>();

    GeocodificacaoService(
            RestClient.Builder builder,
            @Value("${app.localizacao.viacep-url:https://viacep.com.br/ws}") String viaCepUrl,
            @Value("${app.localizacao.photon-url:https://photon.komoot.io/api}") String photonUrl,
            @Value("${app.localizacao.cidades-atendidas:Mossoro}") String[] cidadesAtendidas,
            @Value("${app.localizacao.centro-latitude:-5.1875}") double centroLatitude,
            @Value("${app.localizacao.centro-longitude:-37.3442}") double centroLongitude) {
        this.http = builder.build();
        this.viaCepUrl = viaCepUrl;
        this.photonUrl = photonUrl;
        this.cidadesAtendidas = Arrays.stream(cidadesAtendidas)
                .map(GeocodificacaoService::normalizar)
                .collect(Collectors.toSet());
        this.centroLatitude = centroLatitude;
        this.centroLongitude = centroLongitude;
    }

    @Override
    public EnderecoResolvido resolver(String cep, String numero) {
        String cepLimpo = cep == null ? "" : cep.replaceAll("\\D", "");
        if (!cepLimpo.matches("\\d{8}")) {
            throw new IllegalArgumentException("O CEP deve conter exatamente 8 dígitos!");
        }
        String numeroLimpo = numero == null ? "" : numero.trim();
        String chave = cepLimpo + "|" + numeroLimpo;

        EnderecoResolvido emCache = cache.get(chave);
        if (emCache != null) {
            return emCache;
        }
        EnderecoResolvido resolvido = consultar(cepLimpo, numeroLimpo);
        if (!resolvido.coordenadaAproximada()) {
            cache.put(chave, resolvido);
        }
        return resolvido;
    }

    private EnderecoResolvido consultar(String cep, String numero) {
        ViaCepResposta endereco = buscarCep(cep);
        if (!cidadesAtendidas.contains(normalizar(endereco.localidade()))) {
            throw new OperacaoInvalidaException(
                    "Ainda não atendemos " + endereco.localidade() + "/" + endereco.uf() + "!");
        }
        // CEP geral da cidade (sem rua nem bairro) nao serve: o bairro e o que filtra o feed.
        if (vazio(endereco.bairro())) {
            throw new OperacaoInvalidaException("Este CEP não identifica o bairro. Use o CEP da rua!");
        }

        String logradouro = vazio(endereco.logradouro()) ? null : endereco.logradouro();
        double[] coordenada = logradouro == null ? null : buscarCoordenada(logradouro, numero, endereco);
        boolean aproximada = coordenada == null;
        if (aproximada) {
            coordenada = new double[] { centroLatitude, centroLongitude };
        }
        return new EnderecoResolvido(cep, logradouro, endereco.bairro(), endereco.localidade(), endereco.uf(),
                coordenada[0], coordenada[1], aproximada);
    }

    private ViaCepResposta buscarCep(String cep) {
        ViaCepResposta resposta;
        try {
            resposta = http.get()
                    .uri(viaCepUrl + "/{cep}/json/", cep)
                    .retrieve()
                    .body(ViaCepResposta.class);
        } catch (HttpClientErrorException ex) {
            throw new OperacaoInvalidaException("CEP não encontrado!");
        } catch (RestClientException ex) {
            log.warn("ViaCEP indisponivel ao consultar o CEP {}", cep, ex);
            throw new ServicoExternoIndisponivelException(
                    "Não foi possível consultar o CEP agora. Tente novamente em instantes.");
        }
        if (resposta == null || "true".equalsIgnoreCase(resposta.erro()) || vazio(resposta.localidade())) {
            throw new OperacaoInvalidaException("CEP não encontrado!");
        }
        return resposta;
    }

    // Prefere o ponto com a rua e o numero exatos; senao, o primeiro trecho da rua na mesma cidade.
    // Sem resultado (ou Photon fora do ar) devolve null: quem chama cai no centro da cidade, porque o
    // pino ainda vai ser confirmado no mapa e o cadastro nao deve travar por isso.
    private double[] buscarCoordenada(String logradouro, String numero, ViaCepResposta endereco) {
        String consulta = String.join(", ",
                vazio(numero) ? logradouro : logradouro + " " + numero,
                endereco.bairro(), endereco.localidade(), endereco.uf());
        PhotonResposta resposta;
        try {
            resposta = http.get()
                    .uri(photonUrl + "?q={q}&limit=10&lat={lat}&lon={lon}", consulta, centroLatitude, centroLongitude)
                    .retrieve()
                    .body(PhotonResposta.class);
        } catch (RestClientException ex) {
            log.warn("Photon indisponivel ao geocodificar '{}'", consulta, ex);
            return null;
        }
        if (resposta == null || resposta.features() == null) {
            return null;
        }

        double[] trechoDaRua = null;
        for (PhotonResposta.Feicao feicao : resposta.features()) {
            PhotonResposta.Propriedades p = feicao.properties();
            List<Double> coords = feicao.geometry() == null ? null : feicao.geometry().coordinates();
            if (p == null || coords == null || coords.size() < 2
                    || !normalizar(endereco.localidade()).equals(normalizar(p.city()))) {
                continue;
            }
            boolean mesmaRua = mesmoNome(p.street(), logradouro)
                    || ("street".equals(p.type()) && mesmoNome(p.name(), logradouro));
            if (!mesmaRua) {
                continue;
            }
            double[] ponto = { coords.get(1), coords.get(0) };
            if (!vazio(numero) && numero.equalsIgnoreCase(p.housenumber())) {
                return ponto;
            }
            if (trechoDaRua == null) {
                trechoDaRua = ponto;
            }
        }
        return trechoDaRua;
    }

    // "Avenida Joao da Escossia" e "Avenida João da Escóssia" sao o mesmo nome; abreviacoes
    // (Av., Dr.) sao cobertas quando um nome contem o outro.
    private static boolean mesmoNome(String a, String b) {
        if (vazio(a) || vazio(b)) {
            return false;
        }
        String na = normalizar(a);
        String nb = normalizar(b);
        return na.equals(nb) || na.contains(nb) || nb.contains(na);
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
