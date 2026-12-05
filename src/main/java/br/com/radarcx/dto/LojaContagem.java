package br.com.radarcx.dto;

import java.util.List;

/** Reclamações de uma loja no mês, separadas por canal e com os motivos. */
public record LojaContagem(
        String loja,
        long online,
        long presencial,
        long outros,
        long total,
        List<Contagem> motivos
) {
}
