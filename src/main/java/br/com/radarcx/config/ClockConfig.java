package br.com.radarcx.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Um relógio "injetável". Na aplicação ele é o relógio real (horário de Brasília);
 * nos testes trocamos por um Clock.fixed(...) para controlar o "agora"
 * e testar regras de data sem depender da hora em que o teste roda.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }
}
