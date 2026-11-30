package br.edu.ufersa.pw.bairro.negocio.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

// PUT exige todos os campos deste recurso. So o dono do negocio (ou um ADMIN) pode chamar esse
// endpoint (checagem acontece no controller/service, nao aqui). Se o CEP mudar, o pino nao volta
// sozinho para a rua nova: vale a latitude/longitude enviada.
public record NegocioUpdate(
        @NotBlank(message = "O nome é obrigatório!")
        String nome,

        @NotNull(message = "A categoria é obrigatória!")
        CategoriaNegocio categoria,

        @NotBlank(message = "O CEP é obrigatório!")
        @Pattern(regexp = "\\d{8}", message = "O CEP deve conter exatamente 8 dígitos!")
        String cep,

        @NotBlank(message = "O número é obrigatório!")
        String numero,

        @NotBlank(message = "A descrição é obrigatória!")
        @Size(max = 500, message = "A descrição deve ter no máximo 500 caracteres.")
        String descricao,

        @NotNull(message = "A latitude é obrigatória!")
        @DecimalMin(value = "-90.0", message = "A latitude deve estar entre -90 e 90!")
        @DecimalMax(value = "90.0", message = "A latitude deve estar entre -90 e 90!")
        Double latitude,

        @NotNull(message = "A longitude é obrigatória!")
        @DecimalMin(value = "-180.0", message = "A longitude deve estar entre -180 e 180!")
        @DecimalMax(value = "180.0", message = "A longitude deve estar entre -180 e 180!")
        Double longitude,

        // Opcional; nulo apaga o catalogo (PUT substitui o recurso inteiro).
        @Size(max = 30, message = "O catálogo deve ter no máximo 30 itens.")
        List<@NotBlank(message = "Os itens do catálogo não podem ser vazios!")
             @Size(max = 60, message = "Cada item do catálogo deve ter no máximo 60 caracteres.") String> catalogo
) {
}
