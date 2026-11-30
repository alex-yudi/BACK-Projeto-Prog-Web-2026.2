package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

// Botao "+ Seguir" do perfil. Um usuario segue um negocio no maximo uma vez (unique). Deixar de
// seguir apaga a linha de verdade: nao ha historico a preservar.
@Entity
@Table(name = "seguidores", uniqueConstraints = @UniqueConstraint(columnNames = {"negocio_id", "usuario_id"}))
public class Seguidor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "negocio_id", nullable = false)
    private Negocio negocio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected Seguidor() {
    }

    public Seguidor(Negocio negocio, Usuario usuario) {
        if (negocio == null) {
            throw new IllegalArgumentException("O negócio é obrigatório!");
        }
        if (usuario == null) {
            throw new IllegalArgumentException("O usuário é obrigatório!");
        }
        this.negocio = negocio;
        this.usuario = usuario;
        this.criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }
}
