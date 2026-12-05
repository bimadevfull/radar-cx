package br.com.radarcx.dto;

import br.com.radarcx.entity.ResumoMensal;

public record ResumoMensalResponse(
        int ano,
        int mes,
        Integer totalAtendimentos,
        Integer diasUteis,
        String destaques,
        String acoesSugeridas,
        String observacoes
) {

    public static ResumoMensalResponse de(ResumoMensal r) {
        return new ResumoMensalResponse(r.getAno(), r.getMes(), r.getTotalAtendimentos(), r.getDiasUteis(),
                r.getDestaques(), r.getAcoesSugeridas(), r.getObservacoes());
    }

    /** Mês ainda sem fechamento: devolve tudo vazio em vez de erro 404. */
    public static ResumoMensalResponse vazio(int ano, int mes) {
        return new ResumoMensalResponse(ano, mes, null, null, null, null, null);
    }
}
