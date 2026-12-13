package br.com.radarcx.controller;

import br.com.radarcx.dto.MesResponse;
import br.com.radarcx.service.MesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/meses")
@Tag(name = "Meses", description = "Meses de trabalho: o sistema começa em um mês e o CX cria os próximos")
public class MesController {

    private final MesService mesService;

    public MesController(MesService mesService) {
        this.mesService = mesService;
    }

    @GetMapping
    @Operation(summary = "Lista os meses criados, do mais novo para o mais antigo")
    public List<MesResponse> listar() {
        return mesService.listar().stream().map(MesResponse::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria o próximo mês (o seguinte ao último criado)")
    public MesResponse criarProximo() {
        return MesResponse.de(mesService.criarProximo());
    }
}
