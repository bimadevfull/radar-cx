package br.com.radarcx.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.Optional;

/**
 * Mês em que o sistema começou a ser usado (ex.: radarcx.inicio-operacao=2026-12).
 *
 * Os meses anteriores já têm relatório fechado em PDF, fora do sistema.
 * Por isso nenhuma reclamação pode ter data antes deste mês, e a lista de meses
 * das telas começa nele. Sem a propriedade (modo demonstração), não há limite.
 */
@Component
public class InicioOperacao {

    private final YearMonth mes;

    public InicioOperacao(@Value("${radarcx.inicio-operacao:}") String valor) {
        this.mes = valor == null || valor.isBlank() ? null : YearMonth.parse(valor.trim());
    }

    /** Sem limite: usado nos testes e no modo demonstração. */
    public static InicioOperacao semLimite() {
        return new InicioOperacao("");
    }

    public Optional<YearMonth> mes() {
        return Optional.ofNullable(mes);
    }
}
