package br.edu.ufersa.pw.bairro.localizacao;

import br.edu.ufersa.pw.bairro.localizacao.dto.EnderecoResolvido;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/localizacao")
public class LocalizacaoController {

    private final GeocodificacaoApi geocodificacao;

    LocalizacaoController(GeocodificacaoApi geocodificacao) {
        this.geocodificacao = geocodificacao;
    }

    // GET /api/v1/localizacao/cep/{cep}?numero= - publico: o cadastro de usuario mostra cidade e bairro,
    // e o formulario de negocio posiciona o pino inicial no mapa.
    @GetMapping("/cep/{cep}")
    public ResponseEntity<EnderecoResolvido> resolverCep(
            @PathVariable String cep,
            @RequestParam(required = false) String numero) {
        return ResponseEntity.ok(geocodificacao.resolver(cep, numero));
    }
}
