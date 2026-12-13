package br.com.radarcx.dto;

import java.util.List;

/**
 * Listas para montar os campos de seleção das telas (canais, motivos...).
 */
public record OpcoesResponse(
        List<Opcao> canais,
        List<Opcao> motivos,
        List<Opcao> grupos,
        List<Opcao> status
) {

    /** extra = informação adicional (no motivo: o nome do grupo). */
    public record Opcao(String valor, String descricao, String extra) {
    }
}
