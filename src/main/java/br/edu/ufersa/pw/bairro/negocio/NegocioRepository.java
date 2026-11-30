package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.negocio.dto.BairroResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

interface NegocioRepository extends JpaRepository<Negocio, Long> {

    // GET /api/v1/negocios - Feed e Busca, com bairro/categoria/q todos opcionais (null = sem filtro)
    // O CAST nos parametros de texto e necessario no Postgres: sem ele, um parametro nulo e
    // enviado como bytea e o banco falha com "function lower(bytea) does not exist".
    @Query("""
            SELECT n FROM Negocio n
            WHERE (CAST(:bairro AS string) IS NULL OR n.bairro = :bairro)
              AND (:categoria IS NULL OR n.categoria = :categoria)
              AND (CAST(:q AS string) IS NULL OR LOWER(n.nome) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%')) OR LOWER(n.descricao) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%')))
            """)
    Page<Negocio> buscar(String bairro, CategoriaNegocio categoria, String q, Pageable pageable);

    // GET /api/v1/negocios?lat=&lng=&raio= - pre-filtro por um retangulo em volta do ponto. O service
    // calcula a distancia real (Haversine), descarta os cantos fora do raio, ordena e pagina.
    @Query("""
            SELECT n FROM Negocio n
            WHERE n.latitude BETWEEN :latMin AND :latMax
              AND n.longitude BETWEEN :lngMin AND :lngMax
              AND (:categoria IS NULL OR n.categoria = :categoria)
              AND (CAST(:q AS string) IS NULL OR LOWER(n.nome) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%')) OR LOWER(n.descricao) LIKE LOWER(CONCAT('%', CAST(:q AS string), '%')))
            """)
    List<Negocio> buscarNaArea(CategoriaNegocio categoria, String q,
            double latMin, double latMax, double lngMin, double lngMax);

    // GET /api/v1/negocios/bairros - bairros com negocios geolocalizados, com o centro de cada um.
    @Query("""
            SELECT new br.edu.ufersa.pw.bairro.negocio.dto.BairroResponse(
                n.bairro, n.cidade, n.uf, AVG(n.latitude), AVG(n.longitude))
            FROM Negocio n
            WHERE n.latitude IS NOT NULL AND n.longitude IS NOT NULL
              AND (CAST(:cidade AS string) IS NULL OR n.cidade = :cidade)
            GROUP BY n.bairro, n.cidade, n.uf
            ORDER BY n.bairro
            """)
    List<BairroResponse> listarBairros(String cidade);

    // GET /api/v1/usuarios/me/negocios
    List<Negocio> findByDonoIdOrderByIdDesc(Long donoId);

    // Bulk update: o version sobe para nao passar despercebido a quem tem o negocio carregado. So atinge
    // negocios ativos (@SQLRestriction). Sem clearAutomatically: limparia o contexto de quem publicou o
    // evento e perderia alteracoes pendentes dele (ex.: o soft delete do proprio usuario).
    @Modifying
    @Query("UPDATE Negocio n SET n.dono = null, n.version = n.version + 1 WHERE n.dono.id = :usuarioId")
    void removerDono(Long usuarioId);
}
