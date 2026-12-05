package br.com.radarcx.dto;

import java.util.List;

/** Resultado da importação do CSV: quantas entraram e o que deu errado em cada linha. */
public record ImportacaoResponse(int importadas, int ignoradas, List<String> erros) {
}
