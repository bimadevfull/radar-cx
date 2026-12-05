package br.com.radarcx.dto;

import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Motivo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Dados para registrar ou editar uma reclamação.
 * dataAbertura é opcional: se não vier, vale o momento do cadastro.
 */
public record ReclamacaoRequest(
        @PastOrPresent(message = "A data de abertura não pode estar no futuro.")
        LocalDateTime dataAbertura,

        @NotBlank(message = "O nome do cliente é obrigatório.")
        @Size(max = 80, message = "O nome do cliente pode ter no máximo 80 caracteres.")
        String cliente,

        @Size(max = 30, message = "O ticket pode ter no máximo 30 caracteres.")
        String ticket,

        Long lojaId,

        @NotNull(message = "O canal é obrigatório.")
        Canal canal,

        @NotNull(message = "O motivo é obrigatório.")
        Motivo motivo,

        @Size(max = 500, message = "O detalhe pode ter no máximo 500 caracteres.")
        String detalhe,

        @Size(max = 30, message = "O número do pedido pode ter no máximo 30 caracteres.")
        String numeroPedido
) {
}
