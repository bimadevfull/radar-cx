package br.com.radarcx.controller;

import br.com.radarcx.dto.AtualizarStatusRequest;
import br.com.radarcx.dto.ImportacaoResponse;
import br.com.radarcx.dto.PaginaResponse;
import br.com.radarcx.dto.ReclamacaoRequest;
import br.com.radarcx.dto.ReclamacaoResponse;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.exception.RegraNegocioException;
import br.com.radarcx.service.ImportacaoCsvService;
import br.com.radarcx.service.ReclamacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.List;

/**
 * O controller só recebe a requisição e devolve a resposta.
 * Nenhuma regra de negócio aqui: tudo fica no service.
 */
@RestController
@RequestMapping("/api/reclamacoes")
@Tag(name = "Reclamações", description = "Cadastro e acompanhamento das reclamações dos clientes")
public class ReclamacaoController {

    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final ReclamacaoService reclamacaoService;
    private final ImportacaoCsvService importacaoCsvService;

    public ReclamacaoController(ReclamacaoService reclamacaoService, ImportacaoCsvService importacaoCsvService) {
        this.reclamacaoService = reclamacaoService;
        this.importacaoCsvService = importacaoCsvService;
    }

    @PostMapping
    @Operation(summary = "Cadastra uma reclamação", description = "Começa como ABERTO. O cadastro é validado (ex.: presencial exige loja).")
    public ResponseEntity<ReclamacaoResponse> criar(@Valid @RequestBody ReclamacaoRequest request) {
        ReclamacaoResponse criada = reclamacaoService.criar(request);
        // 201 Created + cabeçalho Location apontando para a reclamação nova
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping
    @Operation(summary = "Lista reclamações com filtros e paginação",
            description = "Todos os filtros são opcionais. 'pendentes=true' traz só as não resolvidas. "
                    + "'busca' procura no nome do cliente, ticket ou nº do pedido. Página começa em 0.")
    public PaginaResponse<ReclamacaoResponse> listar(
            @RequestParam(required = false) Integer ano,
            @RequestParam(required = false) Integer mes,
            @RequestParam(required = false) Long lojaId,
            @RequestParam(required = false) Canal canal,
            @RequestParam(required = false) Motivo motivo,
            @RequestParam(required = false) StatusReclamacao status,
            @RequestParam(defaultValue = "false") boolean pendentes,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho,
            @RequestParam(defaultValue = "recentes") String ordem) {

        Sort sort = "antigas".equals(ordem)
                ? Sort.by(Sort.Direction.ASC, "dataAbertura")
                : Sort.by(Sort.Direction.DESC, "dataAbertura");
        // Math.clamp (Java 21) mantém o tamanho dentro de limites seguros
        Pageable pageable = PageRequest.of(Math.max(pagina, 0), Math.clamp(tamanho, 1, TAMANHO_MAXIMO_PAGINA), sort);
        return reclamacaoService.listar(ano, mes, lojaId, canal, motivo, status, pendentes, busca, pageable);
    }

    @GetMapping("/pendentes")
    @Operation(summary = "Reclamações ainda não resolvidas (abertas e em andamento)")
    public List<ReclamacaoResponse> pendentes() {
        return reclamacaoService.pendentes();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca uma reclamação pelo id")
    public ReclamacaoResponse buscarPorId(@PathVariable Long id) {
        return reclamacaoService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edita uma reclamação (não permitido se já estiver RESOLVIDA)")
    public ReclamacaoResponse atualizar(@PathVariable Long id, @Valid @RequestBody ReclamacaoRequest request) {
        return reclamacaoService.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Muda o status",
            description = "Só anda para frente: ABERTO -> EM_ANDAMENTO -> RESOLVIDO (pode resolver direto). "
                    + "Para RESOLVIDO, envie a resolução.")
    public ReclamacaoResponse atualizarStatus(@PathVariable Long id,
                                              @Valid @RequestBody AtualizarStatusRequest request) {
        return reclamacaoService.atualizarStatus(id, request.status(), request.resolucao());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui uma reclamação")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        reclamacaoService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importa reclamações de um arquivo CSV",
            description = "Colunas separadas por ';': data;cliente;ticket;loja;canal;motivo;detalhe;pedido. "
                    + "Tickets já existentes são ignorados.")
    public ImportacaoResponse importar(@RequestPart("arquivo") MultipartFile arquivo) throws IOException {
        if (arquivo.isEmpty()) {
            throw new RegraNegocioException("Envie um arquivo CSV com pelo menos uma linha.");
        }
        return importacaoCsvService.importar(arquivo.getInputStream());
    }
}
