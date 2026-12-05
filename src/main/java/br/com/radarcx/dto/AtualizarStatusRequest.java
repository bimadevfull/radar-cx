package br.com.radarcx.dto;

import br.com.radarcx.entity.StatusReclamacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Para ir a RESOLVIDO, a resolução (o que foi feito) é obrigatória. */
public record AtualizarStatusRequest(
        @NotNull(message = "O novo status é obrigatório.")
        StatusReclamacao status,

        @Size(max = 1000, message = "A resolução pode ter no máximo 1000 caracteres.")
        String resolucao
) {
}
