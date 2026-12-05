package br.com.radarcx.controller;

import br.com.radarcx.dto.ResumoMensalRequest;
import br.com.radarcx.dto.ResumoMensalResponse;
import br.com.radarcx.service.ResumoMensalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resumos-mensais")
@Tag(name = "Fechamento mensal", description = "Volume do chatbot, dias úteis, destaques e ações do mês")
public class ResumoMensalController {

    private final ResumoMensalService service;

    public ResumoMensalController(ResumoMensalService service) {
        this.service = service;
    }

    @GetMapping("/{ano}/{mes}")
    @Operation(summary = "Busca o fechamento do mês (vem vazio se ainda não foi preenchido)")
    public ResumoMensalResponse buscar(@PathVariable int ano, @PathVariable int mes) {
        return service.buscar(ano, mes);
    }

    @PutMapping("/{ano}/{mes}")
    @Operation(summary = "Salva o fechamento do mês (cria ou atualiza)")
    public ResumoMensalResponse salvar(@PathVariable int ano, @PathVariable int mes,
                                       @Valid @RequestBody ResumoMensalRequest request) {
        return service.salvar(ano, mes, request);
    }
}
