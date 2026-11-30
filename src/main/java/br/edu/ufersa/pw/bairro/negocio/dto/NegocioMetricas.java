package br.edu.ufersa.pw.bairro.negocio.dto;

// GET /api/v1/negocios/{id}/metricas - numeros do Painel do dono.
// visualizacoesSemana: aberturas do perfil por outras pessoas nos ultimos 7 dias.
// avisosParaRevisar: avisos que o dono ainda nao confirmou nem contestou.
public record NegocioMetricas(
        Long negocioId,
        long visualizacoesSemana,
        long seguidores,
        long avisosParaRevisar
) {
}
