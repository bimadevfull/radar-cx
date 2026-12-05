package br.com.radarcx.service;

import br.com.radarcx.dto.Alerta;
import br.com.radarcx.dto.Contagem;
import br.com.radarcx.dto.EcommerceResponse;
import br.com.radarcx.dto.LojaContagem;
import br.com.radarcx.dto.PainelMensalResponse;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.ResumoMensal;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.repository.ReclamacaoRepository;
import br.com.radarcx.repository.ResumoMensalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndicadorServiceTest {

    @Mock
    private ReclamacaoRepository reclamacaoRepository;

    @Mock
    private ResumoMensalRepository resumoMensalRepository;

    private IndicadorService service;

    private final Loja primavera = new Loja("Jardim Primavera", "Campinas");
    private final Loja belaVista = new Loja("Bela Vista", "Sorocaba");

    @BeforeEach
    void configurar() {
        ZoneId zona = ZoneId.of("America/Sao_Paulo");
        Clock relogio = Clock.fixed(LocalDateTime.of(2026, 12, 5, 10, 0).atZone(zona).toInstant(), zona);
        service = new IndicadorService(reclamacaoRepository, resumoMensalRepository, relogio);
    }

    @Test
    void painelContaPorCanalMotivoLojaEComparaComMesAnterior() {
        // Novembro: 4 reclamações. Outubro: 2.
        List<Reclamacao> novembro = List.of(
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, belaVista));
        List<Reclamacao> outubro = List.of(
                reclamacao(Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, belaVista),
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera));
        prepararMeses(novembro, outubro);

        ResumoMensal resumo = new ResumoMensal(2026, 11);
        resumo.setTotalAtendimentos(80);
        resumo.setDiasUteis(20);
        when(resumoMensalRepository.findByAnoAndMes(2026, 11)).thenReturn(Optional.of(resumo));

        PainelMensalResponse p = service.painel(2026, 11);

        assertThat(p.periodo()).isEqualTo("Novembro de 2026");
        assertThat(p.totalReclamacoes()).isEqualTo(4);
        assertThat(p.totalMesAnterior()).isEqualTo(2);
        assertThat(p.atendimentosPorDia()).isEqualTo(4.0);
        assertThat(p.percentualReclamacoes()).isEqualTo(5.0);

        Contagem primeiroMotivo = p.porMotivo().getFirst();
        assertThat(primeiroMotivo.descricao()).isEqualTo("Produto faltando no pedido");
        assertThat(primeiroMotivo.quantidade()).isEqualTo(3);
        assertThat(primeiroMotivo.percentual()).isEqualTo(75.0);
        assertThat(primeiroMotivo.mesAnterior()).isEqualTo(1);

        LojaContagem primeiraLoja = p.porLoja().getFirst();
        assertThat(primeiraLoja.loja()).isEqualTo("Jardim Primavera");
        assertThat(primeiraLoja.online()).isEqualTo(3);
        assertThat(primeiraLoja.presencial()).isZero();
    }

    @Test
    void alertaQuandoMesmaLojaRepeteOMesmoMotivo() {
        List<Reclamacao> lista = new ArrayList<>();
        for (int i = 0; i < IndicadorService.LIMITE_ALERTA; i++) {
            lista.add(reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera));
        }
        lista.add(reclamacao(Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, belaVista));

        List<Alerta> alertas = service.alertas(lista);

        assertThat(alertas).hasSize(1);
        assertThat(alertas.getFirst().loja()).isEqualTo("Jardim Primavera");
        assertThat(alertas.getFirst().quantidade()).isEqualTo(IndicadorService.LIMITE_ALERTA);
    }

    @Test
    void analiseEscreveFrasesComOsNumerosDoMes() {
        List<Reclamacao> novembro = List.of(
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, belaVista));
        prepararMeses(novembro, List.of(reclamacao(Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, belaVista)));
        when(resumoMensalRepository.findByAnoAndMes(2026, 11)).thenReturn(Optional.empty());

        List<String> analise = service.painel(2026, 11).analise();

        assertThat(analise).anyMatch(f -> f.contains("alta de 300,0%"));
        assertThat(analise).anyMatch(f -> f.contains("\"Produto faltando no pedido\" lidera: 3 de 4 reclamações (75,0%)"));
        assertThat(analise).anyMatch(f -> f.contains("Jardim Primavera (3) e Bela Vista (1)"));
        assertThat(analise).anyMatch(f -> f.startsWith("Padrão repetido"));
    }

    @Test
    void ecommerceSeparaPedidoSistemaEIfood() {
        List<Reclamacao> novembro = List.of(
                reclamacao(Canal.ONLINE, Motivo.PRODUTO_FALTANDO, primavera),
                reclamacao(Canal.ONLINE, Motivo.ATRASO_ENTREGA, belaVista),
                reclamacao(Canal.ONLINE, Motivo.NAO_RECEBE_CODIGO, null),
                reclamacao(Canal.IFOOD, Motivo.ATRASO_ENTREGA, primavera),
                reclamacao(Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, belaVista)); // não é e-commerce
        prepararMeses(novembro, List.of());

        EcommerceResponse e = service.ecommerce(2026, 11);

        assertThat(e.total()).isEqualTo(4);
        assertThat(e.pedido()).isEqualTo(2);
        assertThat(e.sistema()).isEqualTo(1);
        assertThat(e.ifood()).isEqualTo(1);
        assertThat(e.porLoja()).extracting(LojaContagem::loja).containsExactlyInAnyOrder("Jardim Primavera", "Bela Vista");
    }

    @Test
    void mesSemReclamacaoTemAnaliseSimples() {
        prepararMeses(List.of(), List.of());
        when(resumoMensalRepository.findByAnoAndMes(2026, 11)).thenReturn(Optional.empty());

        PainelMensalResponse p = service.painel(2026, 11);

        assertThat(p.totalReclamacoes()).isZero();
        assertThat(p.analise()).containsExactly("Nenhuma reclamação registrada em Novembro de 2026.");
    }

    // ------------------------------------------------------------ auxiliares

    private void prepararMeses(List<Reclamacao> novembro, List<Reclamacao> outubro) {
        when(reclamacaoRepository.findByDataAberturaGreaterThanEqualAndDataAberturaLessThanOrderByDataAberturaAsc(
                eq(LocalDateTime.of(2026, 11, 1, 0, 0)), any())).thenReturn(novembro);
        when(reclamacaoRepository.findByDataAberturaGreaterThanEqualAndDataAberturaLessThanOrderByDataAberturaAsc(
                eq(LocalDateTime.of(2026, 10, 1, 0, 0)), any())).thenReturn(outubro);
    }

    private Reclamacao reclamacao(Canal canal, Motivo motivo, Loja loja) {
        Reclamacao r = new Reclamacao(LocalDateTime.of(2026, 11, 10, 9, 0), "Cliente", canal, motivo);
        r.setLoja(loja);
        r.setStatus(StatusReclamacao.ABERTO);
        return r;
    }
}
