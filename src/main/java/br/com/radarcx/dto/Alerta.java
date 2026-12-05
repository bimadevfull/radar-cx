package br.com.radarcx.dto;

/** Padrão que se repete: mesma loja + mesmo motivo várias vezes no mês. */
public record Alerta(String loja, String motivo, long quantidade, String mensagem) {
}
