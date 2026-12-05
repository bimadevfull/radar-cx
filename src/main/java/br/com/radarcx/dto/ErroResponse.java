package br.com.radarcx.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Formato padrão de todas as respostas de erro da API.
 * "campos" só vem preenchido em erros de validação.
 */
public record ErroResponse(
        LocalDateTime timestamp,
        int status,
        String erro,
        String mensagem,
        String caminho,
        List<CampoInvalido> campos
) {

    public record CampoInvalido(String campo, String mensagem) {
    }
}
