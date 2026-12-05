package br.com.radarcx.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI radarCxOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Radar CX API")
                .version("1.0")
                .description("Registro, acompanhamento e análise das reclamações de clientes do "
                        + "Abimael Supermercados (rede fictícia). Dados de exemplo inventados."));
    }
}
