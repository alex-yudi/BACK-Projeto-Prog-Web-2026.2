package br.edu.ufersa.pw.bairro.negocio;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

interface VisualizacaoRepository extends JpaRepository<Visualizacao, Long> {

    long countByNegocioIdAndCriadoEmGreaterThanEqual(Long negocioId, LocalDateTime desde);

    @Modifying
    @Query("DELETE FROM Visualizacao v WHERE v.negocio.id = :negocioId")
    void excluirPorNegocio(Long negocioId);
}
