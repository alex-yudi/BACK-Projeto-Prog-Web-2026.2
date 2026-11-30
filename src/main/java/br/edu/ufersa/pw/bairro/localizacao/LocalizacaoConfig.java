package br.edu.ufersa.pw.bairro.localizacao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
class LocalizacaoConfig {

    private static final Duration TEMPO_LIMITE = Duration.ofSeconds(5);

    // ViaCEP e Photon sao gratuitos e pedem um User-Agent que identifique a aplicacao.
    @Bean
    RestClient.Builder geocodificacaoRestClientBuilder() {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(TEMPO_LIMITE);
        fabrica.setReadTimeout(TEMPO_LIMITE);
        return RestClient.builder()
                .requestFactory(fabrica)
                .defaultHeader(HttpHeaders.USER_AGENT, "bairro-app/1.0 (projeto academico UFERSA)");
    }
}
