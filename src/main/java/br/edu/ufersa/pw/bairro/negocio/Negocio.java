package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.usuario.Usuario;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// Soft delete: repository.delete(...) vira UPDATE em excluido_em e toda consulta ignora
// os excluidos. Como ha @Version, o UPDATE tambem confere e incrementa a versao.
@Entity
@Table(name = "negocios")
@SQLDelete(sql = "UPDATE negocios SET excluido_em = CURRENT_TIMESTAMP, version = version + 1 WHERE id = ? AND version = ?")
@SQLRestriction("excluido_em IS NULL")
public class Negocio {

    private static final int MAXIMO_ITENS_CATALOGO = 30;
    private static final int TAMANHO_MAXIMO_ITEM = 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoriaNegocio categoria;

    @Column(nullable = false)
    private String cep;

    @Column(nullable = false)
    private String numero;

    // Rua vinda do CEP (ViaCEP). Nula quando o CEP nao tem rua.
    private String logradouro;

    @Column(nullable = false)
    private String bairro;

    // cidade, uf, latitude e longitude sao obrigatorios na entidade, mas nulaveis no banco: o
    // ddl-auto=update nao cria coluna NOT NULL em tabela que ja tem linhas (negocios antigos).
    private String cidade;

    @Column(length = 2)
    private String uf;

    // Ponto confirmado no mapa por quem cadastrou (o CEP so sugere a posicao da rua).
    private Double latitude;

    private Double longitude;

    @Column(nullable = false, length = 500)
    private String descricao;

    // Itens que o negocio vende ou oferece (secao "Catalogo" do perfil), na ordem informada pelo dono.
    @ElementCollection
    @CollectionTable(name = "negocio_catalogo", joinColumns = @JoinColumn(name = "negocio_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "item", nullable = false, length = TAMANHO_MAXIMO_ITEM)
    private List<String> catalogo = new ArrayList<>();

    // null = negocio ainda nao reivindicado por nenhum usuario.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dono_id")
    private Usuario dono;

    // Lock otimista: duas alteracoes simultaneas do mesmo negocio (ex.: duas aprovacoes de reivindicacao)
    // fazem a segunda falhar em vez de sobrescrever a primeira. O default cobre linhas ja existentes.
    @Version
    @ColumnDefault("0")
    @Column(nullable = false)
    private Long version;

    // Preenchido so pelo @SQLDelete; nulo = registro ativo.
    @Column(name = "excluido_em")
    private LocalDateTime excluidoEm;

    protected Negocio() {
    }

    public Negocio(String nome, CategoriaNegocio categoria, String cep, String numero, String logradouro,
            String bairro, String cidade, String uf, Double latitude, Double longitude, String descricao,
            List<String> catalogo) {
        atualizar(nome, categoria, cep, numero, logradouro, bairro, cidade, uf, latitude, longitude, descricao,
                catalogo);
    }

    // PUT exige todos os campos deste recurso. logradouro, bairro, cidade e uf vem do CEP, nao do cliente.
    // catalogo nulo = catalogo vazio.
    public void atualizar(String nome, CategoriaNegocio categoria, String cep, String numero, String logradouro,
            String bairro, String cidade, String uf, Double latitude, Double longitude, String descricao,
            List<String> catalogo) {
        List<String> itens = validarCatalogo(catalogo);
        this.catalogo.clear();
        this.catalogo.addAll(itens);
        this.nome = validarNome(nome);
        this.categoria = validarCategoria(categoria);
        this.cep = validarCep(cep);
        this.numero = validarNumero(numero);
        this.logradouro = logradouro == null || logradouro.isBlank() ? null : logradouro;
        this.bairro = validarBairro(bairro);
        this.cidade = validarCidade(cidade);
        this.uf = validarUf(uf);
        this.latitude = validarLatitude(latitude);
        this.longitude = validarLongitude(longitude);
        this.descricao = validarDescricao(descricao);
    }

    // POST /api/v1/negocios/{id}/reivindicacoes - so pode reivindicar quem ainda nao tem dono.
    public void reivindicar(Usuario usuario) {
        if (usuario == null) {
            throw new IllegalArgumentException("O usuário que está reivindicando é obrigatório!");
        }
        if (this.dono != null) {
            throw new IllegalStateException("Este negócio já foi reivindicado!");
        }
        this.dono = usuario;
    }

    private String validarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório!");
        }
        return nome;
    }

    private CategoriaNegocio validarCategoria(CategoriaNegocio categoria) {
        if (categoria == null) {
            throw new IllegalArgumentException("A categoria é obrigatória!");
        }
        return categoria;
    }

    private String validarCep(String cep) {
        if (cep == null || !cep.matches("\\d{8}")) {
            throw new IllegalArgumentException("O CEP deve conter exatamente 8 dígitos!");
        }
        return cep;
    }

    private String validarNumero(String numero) {
        if (numero == null || numero.isBlank()) {
            throw new IllegalArgumentException("O número é obrigatório!");
        }
        return numero;
    }

    private String validarBairro(String bairro) {
        if (bairro == null || bairro.isBlank()) {
            throw new IllegalArgumentException("O bairro é obrigatório!");
        }
        return bairro;
    }

    private String validarCidade(String cidade) {
        if (cidade == null || cidade.isBlank()) {
            throw new IllegalArgumentException("A cidade é obrigatória!");
        }
        return cidade;
    }

    private String validarUf(String uf) {
        if (uf == null || !uf.matches("[A-Za-z]{2}")) {
            throw new IllegalArgumentException("A UF deve ter 2 letras!");
        }
        return uf.toUpperCase();
    }

    private Double validarLatitude(Double latitude) {
        if (latitude == null) {
            throw new IllegalArgumentException("A latitude é obrigatória!");
        }
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("A latitude deve estar entre -90 e 90!");
        }
        return latitude;
    }

    private Double validarLongitude(Double longitude) {
        if (longitude == null) {
            throw new IllegalArgumentException("A longitude é obrigatória!");
        }
        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("A longitude deve estar entre -180 e 180!");
        }
        return longitude;
    }

    private static List<String> validarCatalogo(List<String> catalogo) {
        if (catalogo == null) {
            return List.of();
        }
        if (catalogo.size() > MAXIMO_ITENS_CATALOGO) {
            throw new IllegalArgumentException("O catálogo deve ter no máximo " + MAXIMO_ITENS_CATALOGO + " itens.");
        }
        List<String> itens = new ArrayList<>();
        for (String item : catalogo) {
            if (item == null || item.isBlank()) {
                throw new IllegalArgumentException("Os itens do catálogo não podem ser vazios!");
            }
            if (item.trim().length() > TAMANHO_MAXIMO_ITEM) {
                throw new IllegalArgumentException(
                        "Cada item do catálogo deve ter no máximo " + TAMANHO_MAXIMO_ITEM + " caracteres.");
            }
            itens.add(item.trim());
        }
        return itens;
    }

    private String validarDescricao(String descricao) {
        if (descricao == null || descricao.isBlank()) {
            throw new IllegalArgumentException("A descrição é obrigatória!");
        }
        return descricao;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public CategoriaNegocio getCategoria() {
        return categoria;
    }

    public String getCep() {
        return cep;
    }

    public String getNumero() {
        return numero;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public String getBairro() {
        return bairro;
    }

    public String getCidade() {
        return cidade;
    }

    public String getUf() {
        return uf;
    }

    public Double getLatitude() {
        return latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public String getDescricao() {
        return descricao;
    }

    public List<String> getCatalogo() {
        return List.copyOf(catalogo);
    }

    public Usuario getDono() {
        return dono;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Negocio negocio = (Negocio) o;
        return id != null && id.equals(negocio.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nome, cep, numero);
    }
}
