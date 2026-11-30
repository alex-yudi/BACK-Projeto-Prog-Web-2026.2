package br.edu.ufersa.pw.bairro.usuario;

import br.edu.ufersa.pw.bairro.aviso.AvisoApi;
import br.edu.ufersa.pw.bairro.aviso.dto.AvisoResponse;
import br.edu.ufersa.pw.bairro.localizacao.GeocodificacaoApi;
import br.edu.ufersa.pw.bairro.localizacao.dto.EnderecoResolvido;
import br.edu.ufersa.pw.bairro.usuario.dto.UsuarioAtualizacaoRequest;
import br.edu.ufersa.pw.bairro.usuario.dto.UsuarioRegistroRequest;
import br.edu.ufersa.pw.bairro.usuario.dto.UsuarioResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class UsuarioApplicationService {

    private final UsuarioDomainService domainService;
    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AvisoApi avisoApi; // Injeção da interface do outro módulo
    private final ApplicationEventPublisher eventos;
    private final GeocodificacaoApi geocodificacao;

    UsuarioApplicationService(UsuarioDomainService domainService,
                              UsuarioRepository repository,
                              PasswordEncoder passwordEncoder,
                              AvisoApi avisoApi,
                              ApplicationEventPublisher eventos,
                              GeocodificacaoApi geocodificacao) {
        this.domainService = domainService;
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.avisoApi = avisoApi;
        this.eventos = eventos;
        this.geocodificacao = geocodificacao;
    }

    @Transactional
    public UsuarioResponse cadastrar(UsuarioRegistroRequest request) {
        domainService.validarEmailDisponivel(request.email());
        EnderecoResolvido endereco = geocodificacao.resolver(request.cep(), request.numero());

        Usuario usuario = new Usuario(
                request.nome(),
                request.email(),
                passwordEncoder.encode(request.senha()),
                request.cep(),
                request.numero(),
                endereco.bairro(),
                endereco.cidade(),
                endereco.uf()
        );

        Usuario salvo = repository.save(usuario);

        return mapearParaResponse(salvo);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarPerfil(Usuario usuarioAutenticado) {
        return mapearParaResponse(usuarioAutenticado);
    }

    @Transactional
    public UsuarioResponse atualizarPerfil(Usuario usuarioAutenticado, UsuarioAtualizacaoRequest request) {
        if (!usuarioAutenticado.getEmail().equals(request.email())) {
            domainService.validarEmailDisponivel(request.email());
        }

        EnderecoResolvido endereco = geocodificacao.resolver(request.cep(), request.numero());

        usuarioAutenticado.atualizarPerfil(
                request.nome(),
                request.email(),
                request.cep(),
                request.numero(),
                endereco.bairro(),
                endereco.cidade(),
                endereco.uf()
        );

        Usuario salvo = repository.save(usuarioAutenticado);

        return mapearParaResponse(salvo);
    }

    // Soft delete (a entidade cuida do UPDATE e da anonimizacao do email). Publica o evento na mesma
    // transacao: o modulo negocio escuta e deixa os negocios do usuario sem dono.
    @Transactional
    public void excluirPerfil(Usuario usuarioAutenticado) {
        Long id = usuarioAutenticado.getId();
        repository.delete(usuarioAutenticado);
        eventos.publishEvent(new UsuarioExcluidoEvent(id));
    }

    @Transactional(readOnly = true)
    public List<AvisoResponse> listarAvisosDoUsuario(Usuario usuarioAutenticado, Integer page, Integer size) {
        // Busca real através do contrato entre módulos
        return avisoApi.buscarPorAutorId(usuarioAutenticado.getId(), page, size);
    }

    private UsuarioResponse mapearParaResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getCep(),
                usuario.getNumero(),
                usuario.getBairro(),
                usuario.getCidade(),
                usuario.getUf()
        );
    }
}