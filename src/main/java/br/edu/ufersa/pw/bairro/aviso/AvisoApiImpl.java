package br.edu.ufersa.pw.bairro.aviso;

import br.edu.ufersa.pw.bairro.aviso.dto.AvisoResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class AvisoApiImpl implements AvisoApi {

    private final AvisoRepository avisoRepository;
    private final AvisoApplicationService avisoService;

    public AvisoApiImpl(AvisoRepository avisoRepository, AvisoApplicationService avisoService) {
        this.avisoRepository = avisoRepository;
        this.avisoService = avisoService;
    }

    // Quem pede e o proprio autor (GET /usuarios/me/avisos), entao o meuVoto e o voto dele.
    @Override
    @Transactional(readOnly = true)
    public List<AvisoResponse> buscarPorAutorId(Long autorId, Integer page, Integer size) {
        int pagina = (page != null) ? page : 0;
        int tamanho = (size != null) ? size : 10;
        Pageable pageable = PageRequest.of(pagina, tamanho);

        return avisoRepository.findByAutorId(autorId, pageable)
                .getContent()
                .stream()
                .map(aviso -> avisoService.comContagemDeVotos(aviso, aviso.getAutor()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long contarSemResposta(Long negocioId) {
        return avisoRepository.countByNegocioIdAndRespostaDonoIsNull(negocioId);
    }
}
