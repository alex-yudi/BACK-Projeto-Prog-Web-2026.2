package br.edu.ufersa.pw.bairro.negocio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface SeguidorRepository extends JpaRepository<Seguidor, Long> {

    boolean existsByNegocioIdAndUsuarioId(Long negocioId, Long usuarioId);

    long countByNegocioId(Long negocioId);

    // DELETE /negocios/{id}/seguidores/me - idempotente: nao seguir e o mesmo que ja ter deixado.
    @Modifying
    @Query("DELETE FROM Seguidor s WHERE s.negocio.id = :negocioId AND s.usuario.id = :usuarioId")
    void deixarDeSeguir(Long negocioId, Long usuarioId);

    @Modifying
    @Query("DELETE FROM Seguidor s WHERE s.negocio.id = :negocioId")
    void excluirPorNegocio(Long negocioId);

    @Modifying
    @Query("DELETE FROM Seguidor s WHERE s.usuario.id = :usuarioId")
    void excluirPorUsuario(Long usuarioId);
}
