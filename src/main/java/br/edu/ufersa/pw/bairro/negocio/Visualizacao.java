package br.edu.ufersa.pw.bairro.negocio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

// Uma abertura do perfil do negocio (GET /negocios/{id}) por alguem que nao e o dono.
// A metrica "visualizacoes na semana" conta as linhas dos ultimos 7 dias.
@Entity
@Table(name = "visualizacoes")
public class Visualizacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "negocio_id", nullable = false)
    private Negocio negocio;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    protected Visualizacao() {
    }

    public Visualizacao(Negocio negocio) {
        if (negocio == null) {
            throw new IllegalArgumentException("O negócio é obrigatório!");
        }
        this.negocio = negocio;
        this.criadoEm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }
}
