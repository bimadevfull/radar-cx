package br.com.radarcx.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Formato próprio de paginação. Devolver o Page do Spring direto expõe
 * detalhes internos; com este record o JSON fica estável e fácil de ler.
 */
public record PaginaResponse<T>(
        List<T> conteudo,
        int pagina,
        int tamanho,
        long totalElementos,
        int totalPaginas
) {

    public static <T> PaginaResponse<T> de(Page<T> page) {
        return new PaginaResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
