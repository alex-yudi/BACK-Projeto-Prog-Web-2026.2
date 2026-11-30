package br.edu.ufersa.pw.bairro.usuario;

import br.edu.ufersa.pw.bairro.shared.exception.AcessoNegadoException;
import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

// Soft delete: exclui a conta (repository.delete) vira UPDATE em excluido_em, e a query fica invisivel
// para qualquer consulta (login incluido - UserDetailsServiceImpl usa o mesmo repository). O email
// original e anonimizado no mesmo UPDATE, porque a constraint UNIQUE da coluna e fisica e nao enxerga
// o @SQLRestriction: sem isso, o e-mail excluido nunca poderia ser reaproveitado em um novo cadastro.
@Entity
@Table(name = "usuarios")
@SQLDelete(sql = "UPDATE usuarios SET excluido_em = CURRENT_TIMESTAMP, email = CONCAT('excluido-', id, '@removido.invalid') WHERE id = ?")
@SQLRestriction("excluido_em IS NULL")
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String senha;

    @Column(nullable = false)
    private String cep;

    @Column(nullable = false)
    private String numero;

    // Vem do CEP (ViaCEP). Obrigatorios na entidade, nulaveis no banco por causa das contas antigas.
    // O bairro e o filtro padrao do feed quando o usuario nao libera o GPS.
    private String bairro;

    private String cidade;

    @Column(length = 2)
    private String uf;

    // Default no banco: linhas anteriores ao role viram USER, nunca ADMIN.
    @ColumnDefault("'USER'")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role;

    // Preenchido so pelo @SQLDelete; nulo = conta ativa.
    @Column(name = "excluido_em")
    private LocalDateTime excluidoEm;

    protected Usuario() {
    }

    // Recebe a senha ja codificada (BCrypt); a regra de tamanho da senha em texto puro
    // vive no UsuarioRegistroRequest. O cadastro sempre cria USER - ADMIN nunca vem do cliente.
    // bairro, cidade e uf vem do CEP resolvido pelo service, nao do cliente.
    public Usuario(String nome, String email, String senhaCodificada, String cep, String numero,
            String bairro, String cidade, String uf) {
        this.senha = validarSenhaCodificada(senhaCodificada);
        this.role = UserRole.USER;
        atualizarPerfil(nome, email, cep, numero, bairro, cidade, uf);
    }

    // PUT exige todos os campos deste recurso, exceto senha - troca de senha e uma acao a parte.
    public void atualizarPerfil(String nome, String email, String cep, String numero,
            String bairro, String cidade, String uf) {
        this.nome = validarNome(nome);
        this.email = validarEmail(email);
        this.cep = validarCep(cep);
        this.numero = validarNumero(numero);
        this.bairro = validarObrigatorio(bairro, "O bairro é obrigatório!");
        this.cidade = validarObrigatorio(cidade, "A cidade é obrigatória!");
        this.uf = validarObrigatorio(uf, "A UF é obrigatória!").toUpperCase();
    }

    private String validarObrigatorio(String valor, String mensagem) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensagem);
        }
        return valor;
    }

    private String validarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório!");
        }
        return nome;
    }

    private String validarEmail(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("O email informado não é válido!");
        }
        return email;
    }

    private String validarSenhaCodificada(String senhaCodificada) {
        if (senhaCodificada == null || senhaCodificada.isBlank()) {
            throw new IllegalArgumentException("A senha é obrigatória!");
        }
        return senhaCodificada;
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

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    // UserDetails: o "username" de login e o e-mail (e o subject do JWT).
    @Override
    public String getUsername() {
        return email;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return senha;
    }

    public String getCep() {
        return cep;
    }

    public String getNumero() {
        return numero;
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

    public UserRole getRole() {return role;}

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    // Regra de moderacao: so o dono/autor (donoId) ou um ADMIN altera o recurso; os demais recebem 403.
    // Recurso sem dono (donoId nulo) so pode ser alterado por ADMIN.
    public void exigirDonoOuAdmin(Long donoId, String mensagem) {
        boolean dono = donoId != null && donoId.equals(id);
        if (!dono && !isAdmin()) {
            throw new AcessoNegadoException(mensagem);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Usuario usuario = (Usuario) o;
        return id != null && id.equals(usuario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities(){
        if(this.role == UserRole.ADMIN){
            return List.of(
                    new SimpleGrantedAuthority("ROLE_ADMIN"),
                    new SimpleGrantedAuthority("ROLE_USER")
            );
        }

        return List.of(new SimpleGrantedAuthority("ROLE_USER"));
    }
}
