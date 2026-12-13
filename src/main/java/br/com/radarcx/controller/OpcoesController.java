package br.com.radarcx.controller;

import br.com.radarcx.dto.OpcoesResponse;
import br.com.radarcx.dto.OpcoesResponse.Opcao;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.GrupoMotivo;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.service.ReclamacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/**
 * Devolve as listas dos enums. Assim as telas montam os campos de seleção
 * a partir do back-end: se um motivo novo for criado no Java, a tela já mostra.
 */
@RestController
@RequestMapping("/api/opcoes")
@Tag(name = "Opções", description = "Listas para os campos de seleção das telas")
public class OpcoesController {

    private final ReclamacaoService reclamacaoService;

    public OpcoesController(ReclamacaoService reclamacaoService) {
        this.reclamacaoService = reclamacaoService;
    }

    @GetMapping
    @Operation(summary = "Primeiro mês com dados, canais, motivos (com o grupo), grupos e status")
    public OpcoesResponse listar() {
        return new OpcoesResponse(
                reclamacaoService.primeiroMes().toString(),
                Arrays.stream(Canal.values()).map(c -> new Opcao(c.name(), c.getDescricao(), null)).toList(),
                Arrays.stream(Motivo.values())
                        .map(m -> new Opcao(m.name(), m.getDescricao(), m.getGrupo().getDescricao())).toList(),
                Arrays.stream(GrupoMotivo.values()).map(g -> new Opcao(g.name(), g.getDescricao(), null)).toList(),
                Arrays.stream(StatusReclamacao.values()).map(s -> new Opcao(s.name(), s.getDescricao(), null)).toList()
        );
    }
}
