package br.com.radarcx.dto;

import java.util.List;

/** Quantidade mês a mês (ex.: "Marca própria" nos últimos 6 meses). */
public record EvolucaoResponse(String titulo, List<String> meses, List<Long> quantidades) {
}
