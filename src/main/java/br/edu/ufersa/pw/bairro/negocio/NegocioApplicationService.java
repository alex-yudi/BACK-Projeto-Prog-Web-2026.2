package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.aviso.AvisoApi;
import br.edu.ufersa.pw.bairro.localizacao.Distancia;
import br.edu.ufersa.pw.bairro.localizacao.GeocodificacaoApi;
import br.edu.ufersa.pw.bairro.localizacao.dto.EnderecoResolvido;
import br.edu.ufersa.pw.bairro.negocio.dto.BairroResponse;
import br.edu.ufersa.pw.bairro.negocio.dto.CategoriaNegocio;
import br.edu.ufersa.pw.bairro.negocio.dto.DecisaoReivindicacao;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioCreate;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioMetricas;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioResponse;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioUpdate;
import br.edu.ufersa.pw.bairro.negocio.dto.ReivindicacaoDecisao;
import br.edu.ufersa.pw.bairro.negocio.dto.ReivindicacaoRequest;
import br.edu.ufersa.pw.bairro.negocio.dto.ReivindicacaoResponse;
import br.edu.ufersa.pw.bairro.shared.Paginacao;
import br.edu.ufersa.pw.bairro.shared.exception.EntidadeNaoEncontradaException;
import br.edu.ufersa.pw.bairro.usuario.Usuario;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
class NegocioApplicationService {

    // Raio maximo da busca por proximidade (regra: ate 5 km da posicao do usuario).
    private static final int RAIO_MAXIMO_METROS = 5000;
    private static final double METROS_POR_GRAU_DE_LATITUDE = 111_320;
    private static final int DIAS_DAS_VISUALIZACOES = 7;

    private final NegocioDomainService domainService;
    private final NegocioRepository repository;
    private final ReivindicacaoRepository reivindicacaoRepository;
    private final SeguidorRepository seguidorRepository;
    private final VisualizacaoRepository visualizacaoRepository;
    private final NegocioMapper mapper;
    private final ReivindicacaoMapper reivindicacaoMapper;
    private final ApplicationEventPublisher eventos;
    private final GeocodificacaoApi geocodificacao;
    private final AvisoApi avisoApi;

    NegocioApplicationService(NegocioDomainService domainService, NegocioRepository repository,
            ReivindicacaoRepository reivindicacaoRepository, SeguidorRepository seguidorRepository,
            VisualizacaoRepository visualizacaoRepository, NegocioMapper mapper,
            ReivindicacaoMapper reivindicacaoMapper, ApplicationEventPublisher eventos,
            GeocodificacaoApi geocodificacao, AvisoApi avisoApi) {
        this.domainService = domainService;
        this.repository = repository;
        this.reivindicacaoRepository = reivindicacaoRepository;
        this.seguidorRepository = seguidorRepository;
        this.visualizacaoRepository = visualizacaoRepository;
        this.mapper = mapper;
        this.reivindicacaoMapper = reivindicacaoMapper;
        this.eventos = eventos;
        this.geocodificacao = geocodificacao;
        this.avisoApi = avisoApi;
    }

    @Transactional
    NegocioResponse cadastrar(Usuario autenticado, NegocioCreate dto) {
        EnderecoResolvido endereco = geocodificacao.resolver(dto.cep(), dto.numero());
        Negocio negocio = mapper.toEntity(dto, endereco);
        domainService.definirDonoNoCadastro(negocio, autenticado);
        return mapper.toResponse(repository.save(negocio));
    }

    // Perfil do negocio. Cada abertura por quem nao e o dono conta como visualizacao (metricas do
    // Painel). Com token, seguindo diz se o usuario segue o negocio; para visitante fica nulo.
    @Transactional
    NegocioResponse buscarPorId(Long id, Usuario autenticado) {
        Negocio negocio = obter(id);
        Long donoId = negocio.getDono() == null ? null : negocio.getDono().getId();
        if (autenticado == null || !autenticado.getId().equals(donoId)) {
            visualizacaoRepository.save(new Visualizacao(negocio));
        }
        Boolean seguindo = autenticado == null ? null
                : seguidorRepository.existsByNegocioIdAndUsuarioId(id, autenticado.getId());
        return mapper.toResponse(negocio).comSeguindo(seguindo);
    }

    // GET /api/v1/usuarios/me/negocios - mais recentes primeiro.
    @Transactional(readOnly = true)
    List<NegocioResponse> listarDoDono(Usuario autenticado) {
        return mapper.toResponseList(repository.findByDonoIdOrderByIdDesc(autenticado.getId()));
    }

    // Numeros do Painel: so o dono do negocio ou um ADMIN ve.
    @Transactional(readOnly = true)
    NegocioMetricas metricas(Usuario autenticado, Long id) {
        Negocio negocio = obter(id);
        domainService.exigirDonoOuAdminParaVerMetricas(autenticado, negocio);
        return new NegocioMetricas(
                id,
                visualizacaoRepository.countByNegocioIdAndCriadoEmGreaterThanEqual(id,
                        LocalDateTime.now().minusDays(DIAS_DAS_VISUALIZACOES)),
                seguidorRepository.countByNegocioId(id),
                avisoApi.contarSemResposta(id));
    }

    // PUT /negocios/{id}/seguidores/me - idempotente: seguir de novo nao duplica.
    @Transactional
    void seguir(Usuario autenticado, Long id) {
        Negocio negocio = obter(id);
        domainService.validarSeguir(autenticado, negocio);
        if (!seguidorRepository.existsByNegocioIdAndUsuarioId(id, autenticado.getId())) {
            seguidorRepository.save(new Seguidor(negocio, autenticado));
        }
    }

    @Transactional
    void deixarDeSeguir(Usuario autenticado, Long id) {
        obter(id);
        seguidorRepository.deixarDeSeguir(id, autenticado.getId());
    }

    // Tres modos, conforme a regra de localizacao:
    // - com raio (GPS liberado, proprio bairro): negocios a ate raio metros de lat/lng, do mais perto ao
    //   mais longe. O bairro e ignorado de proposito, porque o raio pode alcancar bairros vizinhos;
    // - com lat/lng sem raio (outro bairro escolhido): todos do bairro, com a distancia preenchida;
    // - sem lat/lng (GPS negado): todos do bairro, sem distancia.
    @Transactional(readOnly = true)
    List<NegocioResponse> listar(String bairro, CategoriaNegocio categoria, String q,
            Double lat, Double lng, Integer raio, Integer page, Integer size) {
        validarPontoDeReferencia(lat, lng, raio);
        String termo = (q == null || q.isBlank()) ? null : q.trim();
        String filtroBairro = (bairro == null || bairro.isBlank()) ? null : bairro.trim();
        var categoriaDominio = mapper.toDomain(categoria);
        Pageable pagina = Paginacao.de(page, size);

        if (raio != null) {
            return listarNoRaio(categoriaDominio, termo, lat, lng, raio, pagina);
        }
        List<NegocioResponse> negocios = mapper.toResponseList(
                repository.buscar(filtroBairro, categoriaDominio, termo, pagina).getContent());
        if (lat == null) {
            return negocios;
        }
        return negocios.stream().map(n -> n.comDistancia(distancia(n, lat, lng))).toList();
    }

    // Bairros com negocios geolocalizados (lista fechada do seletor de bairro). cidade nula = todas.
    @Transactional(readOnly = true)
    List<BairroResponse> listarBairros(String cidade) {
        String filtroCidade = (cidade == null || cidade.isBlank()) ? null : cidade.trim();
        return repository.listarBairros(filtroCidade);
    }

    @Transactional
    NegocioResponse atualizar(Usuario autenticado, Long id, NegocioUpdate dto) {
        Negocio negocio = obter(id);
        domainService.exigirDonoOuAdmin(autenticado, negocio);
        EnderecoResolvido endereco = geocodificacao.resolver(dto.cep(), dto.numero());
        mapper.atualizarEntidade(dto, endereco, negocio);
        return mapper.toResponse(negocio);
    }

    @Transactional
    void excluir(Usuario autenticado, Long id) {
        Negocio negocio = obter(id);
        domainService.exigirDonoOuAdmin(autenticado, negocio);
        seguidorRepository.excluirPorNegocio(id);
        visualizacaoRepository.excluirPorNegocio(id);
        repository.delete(negocio);
        eventos.publishEvent(new NegocioExcluidoEvent(id));
    }

    // Solicita a reivindicacao de um negocio sem dono. So vira dono de fato
    // quando um ADMIN aprovar.
    @Transactional
    ReivindicacaoResponse reivindicar(Usuario autenticado, Long negocioId, ReivindicacaoRequest request) {
        Negocio negocio = obter(negocioId);
        domainService.validarReivindicacao(negocio);

        String justificativa = request != null ? request.justificativa() : null;
        Reivindicacao salva = reivindicacaoRepository.save(new Reivindicacao(negocio, autenticado, justificativa));
        return reivindicacaoMapper.toResponse(salva);
    }

    // ADMIN decide uma reivindicacao pendente. Aprovar torna o solicitante dono do
    // negocio e
    // rejeita automaticamente as demais pendentes do mesmo negocio; rejeitar
    // so marca esta.
    // 404 se a reivindicacao ou o negocio nao existem/foram excluidos; 409 em
    // corrida (@Version do Negocio
    // ou reivindicacao ja decidida por outra requisicao).
    @Transactional
    ReivindicacaoResponse decidir(Usuario admin, Long reivindicacaoId, ReivindicacaoDecisao dto) {
        domainService.exigirAdmin(admin);
        Reivindicacao reivindicacao = reivindicacaoRepository.findById(reivindicacaoId)
                .orElseThrow(() -> new EntidadeNaoEncontradaException(
                        "Reivindicação " + reivindicacaoId + " não encontrada."));
        Negocio negocio = obter(reivindicacao.getNegocio().getId());

        if (dto.status() == DecisaoReivindicacao.APROVADA) {
            reivindicacao.aprovar(admin);
            negocio.reivindicar(reivindicacao.getUsuario());
            for (Reivindicacao pendente : reivindicacaoRepository.findByNegocioIdAndStatusAndIdNot(
                    negocio.getId(), StatusReivindicacao.PENDENTE, reivindicacao.getId())) {
                pendente.rejeitar(admin);
            }
        } else {
            reivindicacao.rejeitar(admin);
        }
        return reivindicacaoMapper.toResponse(reivindicacao);
    }

    // Tela do ADMIN: lista as reivindicacoes, com filtro opcional por status (nulo = todas).
    @Transactional(readOnly = true)
    List<ReivindicacaoResponse> listarReivindicacoes(Usuario admin, br.edu.ufersa.pw.bairro.negocio.dto.StatusReivindicacao statusDto,
            Integer page, Integer size) {
        domainService.exigirAdmin(admin);
        StatusReivindicacao status = statusDto == null ? null : reivindicacaoMapper.toDomain(statusDto);
        return reivindicacaoMapper.toResponseList(
                reivindicacaoRepository.buscar(status, Paginacao.de(page, size)).getContent());
    }

    // O retangulo em volta do ponto limita o que vem do banco; a distancia real decide quem fica.
    // Com poucos negocios por cidade, ordenar e paginar em memoria sai mais simples que SQL nativo.
    private List<NegocioResponse> listarNoRaio(br.edu.ufersa.pw.bairro.negocio.CategoriaNegocio categoria,
            String termo, double lat, double lng, int raio, Pageable pagina) {
        double grausLat = raio / METROS_POR_GRAU_DE_LATITUDE;
        double grausLng = raio / (METROS_POR_GRAU_DE_LATITUDE * Math.cos(Math.toRadians(lat)));
        return repository.buscarNaArea(categoria, termo, lat - grausLat, lat + grausLat, lng - grausLng, lng + grausLng)
                .stream()
                .map(n -> mapper.toResponse(n).comDistancia(
                        (int) Math.round(Distancia.metros(lat, lng, n.getLatitude(), n.getLongitude()))))
                .filter(n -> n.distanciaMetros() <= raio)
                .sorted(Comparator.comparing(NegocioResponse::distanciaMetros))
                .skip((long) pagina.getPageNumber() * pagina.getPageSize())
                .limit(pagina.getPageSize())
                .toList();
    }

    // Negocio antigo, sem coordenada, fica sem distancia.
    private Integer distancia(NegocioResponse negocio, double lat, double lng) {
        if (negocio.latitude() == null || negocio.longitude() == null) {
            return null;
        }
        return (int) Math.round(Distancia.metros(lat, lng, negocio.latitude(), negocio.longitude()));
    }

    private void validarPontoDeReferencia(Double lat, Double lng, Integer raio) {
        if ((lat == null) != (lng == null)) {
            throw new IllegalArgumentException("Informe lat e lng juntos!");
        }
        if (lat != null && (lat < -90 || lat > 90 || lng < -180 || lng > 180)) {
            throw new IllegalArgumentException("Coordenadas inválidas!");
        }
        if (raio != null) {
            if (lat == null) {
                throw new IllegalArgumentException("A busca por raio exige lat e lng!");
            }
            if (raio < 1 || raio > RAIO_MAXIMO_METROS) {
                throw new IllegalArgumentException("O raio deve estar entre 1 e " + RAIO_MAXIMO_METROS + " metros!");
            }
        }
    }

    private Negocio obter(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntidadeNaoEncontradaException("Negócio " + id + " não encontrado."));
    }
}
