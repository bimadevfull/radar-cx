package br.com.radarcx.config;

import br.com.radarcx.service.MesService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Ao ligar pela primeira vez, cria o mês de início (ex.: dezembro de 2026). */
@Component
@Order(2) // depois da carga de dados de exemplo, que já cria os meses dela
public class MesInicial implements CommandLineRunner {

    private final MesService mesService;

    public MesInicial(MesService mesService) {
        this.mesService = mesService;
    }

    @Override
    public void run(String... args) {
        mesService.garantirMesInicial();
    }
}
