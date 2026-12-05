package br.com.radarcx.dto;

import java.util.List;

/**
 * Visão do relatório de e-commerce:
 * reclamação de PEDIDO (entrega, mercadoria, entregador),
 * reclamação de SISTEMA (código, app, site) e iFood.
 */
public record EcommerceResponse(
        int ano,
        int mes,
        String periodo,
        long total,
        long pedido,
        long sistema,
        long ifood,
        long totalMesAnterior,
        List<Contagem> assuntosPedido,
        List<Contagem> assuntosSistema,
        List<LojaContagem> porLoja,
        List<String> analise,
        List<ReclamacaoResponse> ocorrencias
) {
}
