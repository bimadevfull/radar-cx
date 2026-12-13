package br.com.radarcx.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Na versão desktop (.exe), abre o navegador sozinho assim que o sistema termina de ligar.
 * Só é ativada quando radarcx.abrir-navegador=true (perfil "desktop").
 */
@Component
@ConditionalOnProperty(name = "radarcx.abrir-navegador", havingValue = "true")
public class AbrirNavegador {

    private static final Logger log = LoggerFactory.getLogger(AbrirNavegador.class);

    private final Environment environment;

    public AbrirNavegador(Environment environment) {
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void abrir() {
        String url = "http://localhost:" + environment.getProperty("local.server.port", "8080");
        log.info("Radar CX rodando em {} . Para desligar, feche esta janela.", url);

        String sistema = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String[] comando;
        if (sistema.contains("win")) {
            comando = new String[]{"rundll32", "url.dll,FileProtocolHandler", url};
        } else if (sistema.contains("mac")) {
            comando = new String[]{"open", url};
        } else {
            comando = new String[]{"xdg-open", url};
        }
        try {
            new ProcessBuilder(comando).start();
        } catch (Exception e) {
            // Se não conseguir abrir, a pessoa abre o endereço manualmente
            log.warn("Não foi possível abrir o navegador. Acesse {} manualmente.", url);
        }
    }
}
