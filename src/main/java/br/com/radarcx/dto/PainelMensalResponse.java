package br.com.radarcx.dto;

import java.util.List;

/**
 * Tudo que o Painel e o Relatório SAC precisam de um mês:
 * os números que antes eram contados à mão, mais as frases de análise.
 */
public record PainelMensalResponse(
        int ano,
        int mes,
        String periodo,

        // Volume do chatbot (vem do fechamento mensal; pode ser nulo)
        Integer totalAtendimentos,
        Integer diasUteis,
        Double atendimentosPorDia,
        Double percentualReclamacoes,

        long totalReclamacoes,
        long totalMesAnterior,

        // Acompanhamento
        long abertas,
        long emAndamento,
        long resolvidas,
        Double percentualResolvidasMesmoDia,

        List<Contagem> porCanal,
        List<Contagem> porGrupo,
        List<Contagem> porMotivo,
        List<LojaContagem> porLoja,
        List<Alerta> alertas,

        // Frases de interpretação geradas a partir dos números
        List<String> analise
) {
}
