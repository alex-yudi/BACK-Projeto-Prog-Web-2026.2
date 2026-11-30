package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.usuario.UsuarioExcluidoEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Roda na transacao de quem publicou o evento: se falhar, a exclusao do usuario e desfeita junto.
@Component
class NegocioUsuarioListener {

    private final NegocioRepository repository;
    private final SeguidorRepository seguidorRepository;

    NegocioUsuarioListener(NegocioRepository repository, SeguidorRepository seguidorRepository) {
        this.repository = repository;
        this.seguidorRepository = seguidorRepository;
    }

    // Os negocios do usuario excluido ficam sem dono e podem ser reivindicados de novo, e ele deixa
    // de contar como seguidor.
    @EventListener
    void aoExcluirUsuario(UsuarioExcluidoEvent evento) {
        repository.removerDono(evento.usuarioId());
        seguidorRepository.excluirPorUsuario(evento.usuarioId());
    }
}
