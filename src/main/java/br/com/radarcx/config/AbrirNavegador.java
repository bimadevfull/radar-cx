package br.com.radarcx.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Na versão desktop (.exe), abre a janela do sistema assim que ele termina de ligar
 * e deixa uma mensagem simples na janela preta (console).
 * Só é ativada quando radarcx.abrir-navegador=true (perfil "desktop").
 */
@Component
@ConditionalOnProperty(name = "radarcx.abrir-navegador", havingValue = "true")
public class AbrirNavegador {

    private final Environment environment;

    public AbrirNavegador(Environment environment) {
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void abrir() {
        String url = "http://localhost:" + environment.getProperty("local.server.port", "8080");
        boolean abriu = JanelaDoApp.abrir(url);

        System.out.println();
        System.out.println("  ==============================================");
        System.out.println("   RADAR CX esta funcionando!");
        System.out.println("  ==============================================");
        System.out.println(abriu
                ? "   A janela do sistema abriu automaticamente."
                : "   Abra no navegador: " + url);
        System.out.println("   Endereco: " + url);
        System.out.println();
        System.out.println("   NAO feche esta janela enquanto estiver usando.");
        System.out.println("   Para DESLIGAR o Radar CX, feche esta janela.");
        System.out.println("  ==============================================");
    }
}
