package br.com.radarcx.dto;

/**
 * Uma linha de contagem: "Produto faltando no pedido: 11 (26,8%)".
 * mesAnterior permite mostrar a comparação com o mês passado.
 */
public record Contagem(String chave, String descricao, long quantidade, double percentual, long mesAnterior) {
}
