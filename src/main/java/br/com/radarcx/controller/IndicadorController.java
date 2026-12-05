package br.com.radarcx.controller;

import br.com.radarcx.dto.EcommerceResponse;
import br.com.radarcx.dto.EvolucaoResponse;
import br.com.radarcx.dto.PainelMensalResponse;
import br.com.radarcx.entity.GrupoMotivo;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.service.IndicadorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/indicadores")
@Tag(name = "Indicadores", description = "Números e análise do painel e dos relatórios mensais")
public class IndicadorController {

    private final IndicadorService indicadorService;

    public IndicadorController(IndicadorService indicadorService) {
        this.indicadorService = indicadorService;
    }

    @GetMapping("/painel")
    @Operation(summary = "Resumo do mês (relatório SAC)",
            description = "Sem ano/mês usa o mês atual. Canais, grupos, motivos, lojas, alertas, comparação e frases de análise.")
    public PainelMensalResponse painel(@RequestParam(required = false) Integer ano,
                                       @RequestParam(required = false) Integer mes) {
        return indicadorService.painel(ano, mes);
    }

    @GetMapping("/ecommerce")
    @Operation(summary = "Resumo do mês (relatório e-commerce)", description = "Separa reclamação de pedido, de sistema e iFood.")
    public EcommerceResponse ecommerce(@RequestParam(required = false) Integer ano,
                                       @RequestParam(required = false) Integer mes) {
        return indicadorService.ecommerce(ano, mes);
    }

    @GetMapping("/evolucao")
    @Operation(summary = "Evolução mês a mês",
            description = "Informe um motivo OU um grupo (ou nenhum, para o total). 'meses' vai de 2 a 12.")
    public EvolucaoResponse evolucao(@RequestParam(required = false) Integer ano,
                                     @RequestParam(required = false) Integer mes,
                                     @RequestParam(required = false) Motivo motivo,
                                     @RequestParam(required = false) GrupoMotivo grupo,
                                     @RequestParam(defaultValue = "6") int meses) {
        return indicadorService.evolucao(ano, mes, motivo, grupo, meses);
    }
}
