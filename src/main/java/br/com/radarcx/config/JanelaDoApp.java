package br.com.radarcx.config;

import java.io.File;
import java.util.List;
import java.util.Locale;

/**
 * Abre o Radar CX numa janela "de aplicativo", sem barra de endereço nem abas.
 *
 * No Windows usa o modo --app do Microsoft Edge (que vem em todo Windows 10/11).
 * Se não achar o Edge, tenta o Chrome; se não achar nenhum, abre no navegador padrão.
 */
public final class JanelaDoApp {

    private static final List<String> NAVEGADORES_WINDOWS = List.of(
            "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
            "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
            "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
            "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe");

    private JanelaDoApp() {
    }

    /** Tenta abrir a janela. Devolve false se não conseguiu (aí a pessoa abre o endereço manualmente). */
    public static boolean abrir(String url) {
        String sistema = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (sistema.contains("win")) {
                for (String caminho : NAVEGADORES_WINDOWS) {
                    if (new File(caminho).exists()) {
                        new ProcessBuilder(caminho, "--app=" + url, "--window-size=1440,900").start();
                        return true;
                    }
                }
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (sistema.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
