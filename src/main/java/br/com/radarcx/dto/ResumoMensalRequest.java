package br.com.radarcx.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Dados do fechamento do mês que o CX preenche à mão. Todos opcionais. */
public record ResumoMensalRequest(
        @Min(value = 0, message = "O total de atendimentos não pode ser negativo.")
        Integer totalAtendimentos,

        @Min(value = 0, message = "Dias úteis não pode ser negativo.")
        @Max(value = 31, message = "Um mês tem no máximo 31 dias.")
        Integer diasUteis,

        @Size(max = 2000, message = "Os destaques podem ter no máximo 2000 caracteres.")
        String destaques,

        @Size(max = 3000, message = "As ações podem ter no máximo 3000 caracteres.")
        String acoesSugeridas,

        @Size(max = 2000, message = "As observações podem ter no máximo 2000 caracteres.")
        String observacoes
) {
}
