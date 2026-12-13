package br.com.radarcx.dto;

import java.util.List;

/**
 * Listas para montar os campos de seleção das telas (canais, motivos...).
 * primeiroMes ("2026-12") é onde começa a lista de meses das telas.
 */
public record OpcoesResponse(
        String primeiroMes,
        List<Opcao> canais,
        List<Opcao> motivos,
        List<Opcao> grupos,
        List<Opcao> status
) {

    /** extra = informação adicional (no motivo: o nome do grupo). */
    public record Opcao(String valor, String descricao, String extra) {
    }
}
