package br.com.radarcx.service;

import br.com.radarcx.dto.ImportacaoResponse;
import br.com.radarcx.dto.ReclamacaoRequest;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.exception.RegraNegocioException;
import br.com.radarcx.repository.LojaRepository;
import br.com.radarcx.repository.ReclamacaoRepository;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Importa reclamações de uma planilha CSV (por exemplo, exportada do Blip e ajustada no Excel).
 *
 * Formato esperado, separado por ponto e vírgula (padrão do Excel em português):
 * data;cliente;ticket;loja;canal;motivo;detalhe;pedido
 * 03/11/2026;Ana;50123;Jardim Primavera;Online;Produto faltando no pedido;Arroz 5 kg;2000123
 *
 * Cada linha passa pelas MESMAS regras do cadastro manual (ReclamacaoService.criar).
 * Uma linha com erro não derruba as outras: o erro vai para a lista de retorno.
 */
@Service
public class ImportacaoCsvService {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final int COLUNAS = 8;

    private final ReclamacaoService reclamacaoService;
    private final ReclamacaoRepository reclamacaoRepository;
    private final LojaRepository lojaRepository;

    public ImportacaoCsvService(ReclamacaoService reclamacaoService,
                                ReclamacaoRepository reclamacaoRepository,
                                LojaRepository lojaRepository) {
        this.reclamacaoService = reclamacaoService;
        this.reclamacaoRepository = reclamacaoRepository;
        this.lojaRepository = lojaRepository;
    }

    public ImportacaoResponse importar(InputStream arquivo) {
        int importadas = 0;
        int ignoradas = 0;
        List<String> erros = new ArrayList<>();

        try (BufferedReader leitor = new BufferedReader(new InputStreamReader(arquivo, StandardCharsets.UTF_8))) {
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (numeroLinha == 1) {
                    linha = linha.replace("\uFEFF", ""); // o Excel salva "CSV UTF-8" com um caractere invisível (BOM) no início
                }
                if (linha.isBlank() || (numeroLinha == 1 && normalizar(linha).startsWith("data"))) {
                    continue; // pula linhas vazias e o cabeçalho
                }
                try {
                    ReclamacaoRequest request = converterLinha(linha);
                    if (request.ticket() != null && reclamacaoRepository.existsByTicket(request.ticket())) {
                        ignoradas++; // ticket já importado antes: não duplica
                        continue;
                    }
                    reclamacaoService.criar(request);
                    importadas++;
                } catch (RegraNegocioException | IllegalArgumentException | DateTimeParseException e) {
                    erros.add("Linha " + numeroLinha + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível ler o arquivo CSV.");
        }
        return new ImportacaoResponse(importadas, ignoradas, erros);
    }

    ReclamacaoRequest converterLinha(String linha) {
        // O -1 mantém as colunas vazias do final (ex.: sem número de pedido)
        String[] c = linha.split(";", -1);
        if (c.length < COLUNAS) {
            throw new IllegalArgumentException("esperado " + COLUNAS + " colunas separadas por ';', veio " + c.length + ".");
        }
        String cliente = c[1].trim();
        if (cliente.isEmpty()) {
            throw new IllegalArgumentException("o nome do cliente está vazio.");
        }
        Canal canal = converterCanal(c[4]);
        Motivo motivo = converterMotivo(c[5]);
        Long lojaId = buscarLoja(c[3]).map(Loja::getId).orElse(null);

        return new ReclamacaoRequest(converterData(c[0]), cliente, vazioParaNulo(c[2]), lojaId,
                canal, motivo, vazioParaNulo(c[6]), vazioParaNulo(c[7]));
    }

    private LocalDateTime converterData(String texto) {
        String t = texto.trim();
        if (t.length() > 10) {
            return LocalDateTime.parse(t, DATA_HORA);
        }
        // Só a data: considera 9h da manhã
        return LocalDate.parse(t, DATA).atTime(9, 0);
    }

    // Aceita "Online", "online", "PRESENCIAL", "Presencial (loja)", "iFood"...
    Canal converterCanal(String texto) {
        String t = normalizar(texto);
        for (Canal canal : Canal.values()) {
            if (t.equals(normalizar(canal.name())) || t.equals(normalizar(canal.getDescricao()))
                    || normalizar(canal.getDescricao()).startsWith(t) && !t.isEmpty()) {
                return canal;
            }
        }
        throw new IllegalArgumentException("canal '" + texto.trim() + "' não reconhecido.");
    }

    // Aceita o nome do enum (PRODUTO_FALTANDO) ou a descrição (Produto faltando no pedido)
    Motivo converterMotivo(String texto) {
        String t = normalizar(texto);
        for (Motivo motivo : Motivo.values()) {
            if (t.equals(normalizar(motivo.name())) || t.equals(normalizar(motivo.getDescricao()))) {
                return motivo;
            }
        }
        throw new IllegalArgumentException("motivo '" + texto.trim() + "' não reconhecido.");
    }

    // Loja em branco, "E-commerce" ou "Outros" = sem loja
    private Optional<Loja> buscarLoja(String texto) {
        String nome = texto.trim();
        String n = normalizar(nome);
        if (n.isEmpty() || n.equals("e commerce") || n.equals("ecommerce") || n.equals("outros")) {
            return Optional.empty();
        }
        Optional<Loja> loja = lojaRepository.findByNomeIgnoreCase(nome);
        if (loja.isEmpty()) {
            throw new IllegalArgumentException("loja '" + nome + "' não cadastrada.");
        }
        return loja;
    }

    /** Minúsculas, sem acento e com espaços no lugar de _ / - para comparar textos. */
    static String normalizar(String texto) {
        String semAcento = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return semAcento.toLowerCase().replaceAll("[_/\\-]", " ").replaceAll("\\s+", " ").trim();
    }

    private static String vazioParaNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
