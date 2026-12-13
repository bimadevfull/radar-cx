package br.com.radarcx;

import br.com.radarcx.config.JanelaDoApp;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.net.ServerSocket;

@SpringBootApplication
public class RadarCxApplication {

    private static final int PORTA = 8080;

    public static void main(String[] args) {
        // Versão .exe: se o sistema já está aberto (a pessoa clicou duas vezes),
        // só reabre a janela em vez de tentar ligar de novo e dar erro de porta ocupada.
        if (isModoDesktop() && portaOcupada()) {
            JanelaDoApp.abrir("http://localhost:" + PORTA);
            return;
        }
        if (isModoDesktop()) {
            System.out.println("Ligando o Radar CX, aguarde alguns segundos...");
        }
        SpringApplication.run(RadarCxApplication.class, args);
    }

    private static boolean isModoDesktop() {
        return System.getProperty("spring.profiles.active", "").contains("desktop");
    }

    private static boolean portaOcupada() {
        try (ServerSocket socket = new ServerSocket(PORTA)) {
            return false;
        } catch (Exception e) {
            return true;
        }
    }
}
