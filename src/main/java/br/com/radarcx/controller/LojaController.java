package br.com.radarcx.controller;

import br.com.radarcx.dto.LojaRequest;
import br.com.radarcx.dto.LojaResponse;
import br.com.radarcx.service.LojaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * O controller só recebe a requisição e devolve a resposta.
 * Nenhuma regra de negócio aqui: tudo fica no service.
 */
@RestController
@RequestMapping("/api/lojas")
@Tag(name = "Lojas", description = "Cadastro das lojas da rede")
public class LojaController {

    private final LojaService lojaService;

    public LojaController(LojaService lojaService) {
        this.lojaService = lojaService;
    }

    @GetMapping
    @Operation(summary = "Lista as lojas em ordem alfabética")
    public List<LojaResponse> listar() {
        return lojaService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma loja pelo id")
    public LojaResponse buscarPorId(@PathVariable Long id) {
        return lojaService.buscarPorId(id);
    }

    @PostMapping
    @Operation(summary = "Cadastra uma loja")
    public ResponseEntity<LojaResponse> criar(@Valid @RequestBody LojaRequest request) {
        LojaResponse criada = lojaService.criar(request);
        // 201 Created + cabeçalho Location apontando para a loja nova
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza nome e cidade de uma loja")
    public LojaResponse atualizar(@PathVariable Long id, @Valid @RequestBody LojaRequest request) {
        return lojaService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui uma loja (só se não tiver reclamações)")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        lojaService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
