package br.com.radarcx.service;

import br.com.radarcx.dto.Alerta;
import br.com.radarcx.dto.Contagem;
import br.com.radarcx.dto.EcommerceResponse;
import br.com.radarcx.dto.EvolucaoResponse;
import br.com.radarcx.dto.LojaContagem;
import br.com.radarcx.dto.PainelMensalResponse;
import br.com.radarcx.dto.ReclamacaoResponse;
import br.com.radarcx.dto.ResumoMensalResponse;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Confere que os PDFs são gerados (o arquivo começa com "%PDF") com dados de exemplo. */
@ExtendWith(MockitoExtension.class)
class RelatorioPdfServiceTest {

    @Mock
    private IndicadorService indicadorService;

    @Mock
    private ReclamacaoService reclamacaoService;

    @Mock
    private ResumoMensalService resumoMensalService;

    private RelatorioPdfService service;

    private final Contagem produtoFaltando = new Contagem("PRODUTO_FALTANDO", "Produto faltando no pedido", 3, 75.0, 1);
    private final ReclamacaoResponse exemplo = ReclamacaoResponse.de(exemploReclamacao());

    @BeforeEach
    void configurar() {
        ZoneId zona = ZoneId.of("America/Sao_Paulo");
        Clock relogio = Clock.fixed(LocalDateTime.of(2026, 12, 5, 10, 0).atZone(zona).toInstant(), zona);
        service = new RelatorioPdfService(indicadorService, reclamacaoService, resumoMensalService, relogio);
    }

    @Test
    void geraRelatorioSac() {
        LojaContagem loja = new LojaContagem("Jardim Primavera", 3, 1, 0, 4, List.of(produtoFaltando));
        PainelMensalResponse painel = new PainelMensalResponse(2026, 11, "Novembro de 2026",
                800, 20, 40.0, 0.5, 4, 2, 0, 1, 3, 66.7,
                List.of(new Contagem("ONLINE", "Online (e-commerce)", 3, 75.0, 1)),
                List.of(new Contagem("SEPARACAO_LOGISTICA", "Pedido e entrega", 3, 75.0, 1)),
                List.of(produtoFaltando),
                List.of(loja),
                List.of(new Alerta("Jardim Primavera", "Produto faltando no pedido", 3, "Jardim Primavera teve 3 reclamações.")),
                List.of("4 reclamações no mês: alta de 100,0% em relação ao mês anterior (2)."));
        when(indicadorService.painel(2026, 11)).thenReturn(painel);
        when(resumoMensalService.buscar(2026, 11)).thenReturn(ResumoMensalResponse.vazio(2026, 11));
        when(reclamacaoService.listarDoMes(YearMonth.of(2026, 11))).thenReturn(List.of(exemplo));
        when(indicadorService.evolucao(eq(2026), eq(11), any(), any(), anyInt()))
                .thenReturn(new EvolucaoResponse("Total", List.of("out/26", "nov/26"), List.of(2L, 4L)));

        byte[] pdf = service.gerarSac(2026, 11);

        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }

    @Test
    void geraRelatorioEcommerce() {
        EcommerceResponse e = new EcommerceResponse(2026, 11, "Novembro de 2026", 4, 3, 1, 0, 2,
                List.of(produtoFaltando),
                List.of(new Contagem("NAO_RECEBE_CODIGO", "Não recebeu código de acesso", 1, 100.0, 0)),
                List.of(new LojaContagem("Jardim Primavera", 3, 0, 0, 3, List.of(produtoFaltando))),
                List.of("Produto faltando é o principal motivo."),
                List.of(exemplo));
        when(indicadorService.ecommerce(2026, 11)).thenReturn(e);

        byte[] pdf = service.gerarEcommerce(2026, 11);

        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }

    private static Reclamacao exemploReclamacao() {
        Reclamacao r = new Reclamacao(LocalDateTime.of(2026, 11, 3, 9, 0), "Ana", Canal.ONLINE, Motivo.PRODUTO_FALTANDO);
        r.setLoja(new Loja("Jardim Primavera", "Campinas"));
        r.setTicket("50001");
        r.setDetalhe("Arroz 5 kg");
        r.setNumeroPedido("2100001");
        return r;
    }
}
