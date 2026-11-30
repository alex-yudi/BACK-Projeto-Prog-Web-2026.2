package br.edu.ufersa.pw.bairro.shared.security;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private final SecurityFilter securityFilter;

    public SecurityConfig(SecurityFilter securityFilter) {
        this.securityFilter = securityFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // Usa o corsConfigurationSource abaixo. Precisa vir antes da autorizacao: o preflight
                // (OPTIONS) do navegador nao leva o token e seria barrado como 403.
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm ->
                        sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(req -> {
                    // Verificacao de que a API esta no ar.
                    req.requestMatchers(HttpMethod.GET, "/api/ping").permitAll();
                    // Visitantes: login, cadastro e leitura de feed, busca e perfil de negocio.
                    req.requestMatchers(HttpMethod.POST,
                            "/api/v1/auth/login",
                            "/api/v1/usuarios").permitAll();
                    req.requestMatchers(HttpMethod.GET,
                            "/api/v1/negocios",
                            "/api/v1/negocios/*",
                            "/api/v1/negocios/*/ofertas",
                            "/api/v1/negocios/*/ofertas/*",
                            "/api/v1/negocios/*/avisos",
                            "/api/v1/localizacao/cep/*").permitAll();
                    // Tela do ADMIN para revisar e decidir reivindicacoes de negocio.
                    req.requestMatchers("/api/v1/reivindicacoes", "/api/v1/reivindicacoes/**").hasRole("ADMIN");
                    // O container redireciona 400/404/405 para /error, e esse despacho passa de novo pelo
                    // Security sem o filtro JWT. Sem esta linha, todo erro desses vira 403 com corpo vazio.
                    req.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll();
                    req.anyRequest().authenticated();
                })
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    // Origens do front que podem chamar a API pelo navegador (separadas por virgula).
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.origens-permitidas:http://localhost:5173}") List<String> origens) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origens);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        // O POST devolve a URL do recurso criado no Location; sem isto o front nao consegue ler.
        config.setExposedHeaders(List.of(HttpHeaders.LOCATION));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
