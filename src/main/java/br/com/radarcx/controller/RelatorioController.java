package br.com.radarcx.controller;

import br.com.radarcx.service.RelatorioPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios", description = "Relatórios mensais em PDF")
public class RelatorioController {

    private final RelatorioPdfService relatorioPdfService;

    public RelatorioController(RelatorioPdfService relatorioPdfService) {
        this.relatorioPdfService = relatorioPdfService;
    }

    @GetMapping("/sac.pdf")
    @Operation(summary = "Relatório SAC do mês em PDF")
    public ResponseEntity<byte[]> sac(@RequestParam int ano, @RequestParam int mes) {
        return pdf(relatorioPdfService.gerarSac(ano, mes), "relatorio-sac-%d-%02d.pdf".formatted(ano, mes));
    }

    @GetMapping("/ecommerce.pdf")
    @Operation(summary = "Relatório e-commerce do mês em PDF")
    public ResponseEntity<byte[]> ecommerce(@RequestParam int ano, @RequestParam int mes) {
        return pdf(relatorioPdfService.gerarEcommerce(ano, mes), "relatorio-ecommerce-%d-%02d.pdf".formatted(ano, mes));
    }

    // "inline" abre o PDF no navegador; o usuário pode baixar ou imprimir de lá
    private ResponseEntity<byte[]> pdf(byte[] conteudo, String nomeArquivo) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(nomeArquivo).build().toString())
                .body(conteudo);
    }
}
