package br.com.radarcx.dto;

import br.com.radarcx.service.IndicadorService;

import java.time.YearMonth;

/** Um mês de trabalho: valor "2026-12" e nome "Dezembro de 2026". */
public record MesResponse(String valor, String nome) {

    public static MesResponse de(YearMonth mes) {
        return new MesResponse(mes.getYear() + "-" + mes.getMonthValue(), IndicadorService.nomeDoMes(mes));
    }
}
