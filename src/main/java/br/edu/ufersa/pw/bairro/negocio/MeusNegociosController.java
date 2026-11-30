package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.negocio.dto.NegocioResponse;
import br.edu.ufersa.pw.bairro.usuario.Usuario;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Fica no modulo negocio (e nao no UsuarioController) para o modulo usuario nao depender de negocio.
@RestController
public class MeusNegociosController {

    private final NegocioApplicationService service;

    MeusNegociosController(NegocioApplicationService service) {
        this.service = service;
    }

    // GET /api/v1/usuarios/me/negocios - negocios de que o usuario logado e dono (Painel e Editar negocio)
    @GetMapping("/api/v1/usuarios/me/negocios")
    public ResponseEntity<List<NegocioResponse>> listar(@AuthenticationPrincipal Usuario usuarioAutenticado) {
        return ResponseEntity.ok(service.listarDoDono(usuarioAutenticado));
    }
}
