package br.com.radarcx.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LojaRequest(
        @NotBlank(message = "O nome da loja é obrigatório.")
        @Size(max = 80, message = "O nome pode ter no máximo 80 caracteres.")
        String nome,

        @NotBlank(message = "A cidade é obrigatória.")
        @Size(max = 60, message = "A cidade pode ter no máximo 60 caracteres.")
        String cidade
) {
}
