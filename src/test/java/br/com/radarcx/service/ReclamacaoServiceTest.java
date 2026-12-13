package br.com.radarcx.service;

import br.com.radarcx.config.InicioOperacao;
import br.com.radarcx.dto.ReclamacaoRequest;
import br.com.radarcx.dto.ReclamacaoResponse;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.exception.RecursoNaoEncontradoException;
import br.com.radarcx.exception.RegraNegocioException;
import br.com.radarcx.repository.LojaRepository;
import br.com.radarcx.repository.ReclamacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes de unidade: o banco é trocado por mocks (Mockito),
 * então testamos só as regras do service, rápido e sem subir o Spring.
 */
@ExtendWith(MockitoExtension.class)
class ReclamacaoServiceTest {

    // "Agora" fixo: 10/11/2026 às 10h
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 10, 10, 0);

    @Mock
    private ReclamacaoRepository reclamacaoRepository;

    @Mock
    private LojaRepository lojaRepository;

    private ReclamacaoService service;
    private final Loja loja = new Loja("Jardim Primavera", "Campinas");

    @BeforeEach
    void configurar() {
        ZoneId zona = ZoneId.of("America/Sao_Paulo");
        Clock relogio = Clock.fixed(AGORA.atZone(zona).toInstant(), zona);
        service = new ReclamacaoService(reclamacaoRepository, lojaRepository, relogio);
    }

    // ------------------------------------------------------------ cadastro e validação

    @Test
    void criaReclamacaoAbertaComDataDeAgoraQuandoNaoInformada() {
        when(reclamacaoRepository.save(any(Reclamacao.class))).thenAnswer(inv -> inv.getArgument(0));

        ReclamacaoResponse r = service.criar(request(null, Canal.ONLINE, Motivo.PRODUTO_FALTANDO, null, "2100001"));

        assertThat(r.status()).isEqualTo(StatusReclamacao.ABERTO);
        assertThat(r.dataAbertura()).isEqualTo(AGORA);
        assertThat(r.grupoDescricao()).isEqualTo("Pedido e entrega");
        assertThat(r.numeroPedido()).isEqualTo("2100001");
    }

    @Test
    void presencialSemLojaNaoPodeSerCadastrada() {
        assertThatThrownBy(() -> service.criar(request(null, Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("precisa da loja");
        verify(reclamacaoRepository, never()).save(any());
    }

    @Test
    void falhaDeSistemaSoExisteNoCanalOnline() {
        assertThatThrownBy(() -> service.criar(request(null, Canal.IFOOD, Motivo.NAO_RECEBE_CODIGO, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("canal online");
    }

    @Test
    void falhaDeSistemaNaoTemLoja() {
        when(lojaRepository.findById(1L)).thenReturn(Optional.of(loja));

        assertThatThrownBy(() -> service.criar(request(null, Canal.ONLINE, Motivo.NAO_RECEBE_CODIGO, 1L, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("deixe a loja em branco");
    }

    @Test
    void numeroDePedidoSoValeParaOnlineOuIfood() {
        when(lojaRepository.findById(1L)).thenReturn(Optional.of(loja));

        assertThatThrownBy(() -> service.criar(request(null, Canal.PRESENCIAL, Motivo.COBRANCA_ESTORNO, 1L, "123")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("pedido");
    }

    @Test
    void naoAceitaDataNoFuturo() {
        assertThatThrownBy(() -> service.criar(request(AGORA.plusDays(1), Canal.ONLINE, Motivo.ATRASO_ENTREGA, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("futuro");
    }

    @Test
    void lojaInexistenteDaErro404() {
        when(lojaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.criar(request(null, Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM, 99L, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void naoAceitaReclamacaoAntesDoInicioDoSistema() {
        ZoneId zona = ZoneId.of("America/Sao_Paulo");
        ReclamacaoService comInicio = new ReclamacaoService(reclamacaoRepository, lojaRepository,
                Clock.fixed(LocalDateTime.of(2026, 12, 13, 10, 0).atZone(zona).toInstant(), zona),
                new InicioOperacao("2026-12"));

        assertThatThrownBy(() -> comInicio.criar(request(LocalDateTime.of(2026, 11, 30, 18, 0),
                Canal.ONLINE, Motivo.ATRASO_ENTREGA, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("começa em dezembro de 2026");
        verify(reclamacaoRepository, never()).save(any());
    }

    @Test
    void naoAceitaReclamacaoNumMesQueAindaNaoFoiCriado() {
        MesService mesService = org.mockito.Mockito.mock(MesService.class);
        when(mesService.existe(java.time.YearMonth.of(2026, 11))).thenReturn(false);
        ReclamacaoService comMeses = new ReclamacaoService(reclamacaoRepository, lojaRepository,
                Clock.fixed(AGORA.atZone(ZoneId.of("America/Sao_Paulo")).toInstant(), ZoneId.of("America/Sao_Paulo")),
                InicioOperacao.semLimite(), mesService);

        assertThatThrownBy(() -> comMeses.criar(request(null, Canal.ONLINE, Motivo.ATRASO_ENTREGA, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ainda não foi criado");
        verify(reclamacaoRepository, never()).save(any());
    }

    // ------------------------------------------------------------ status

    @Test
    void podeResolverDiretoDeAbertoInformandoOQueFoiFeito() {
        Reclamacao r = reclamacaoExistente(StatusReclamacao.ABERTO);

        ReclamacaoResponse resposta = service.atualizarStatus(1L, StatusReclamacao.RESOLVIDO,
                "Troca realizada na loja com a nota fiscal.");

        assertThat(resposta.status()).isEqualTo(StatusReclamacao.RESOLVIDO);
        assertThat(r.getResolucao()).isEqualTo("Troca realizada na loja com a nota fiscal.");
        assertThat(r.getDataResolucao()).isEqualTo(AGORA);
    }

    @Test
    void podeColocarEmAndamentoSemResolucao() {
        reclamacaoExistente(StatusReclamacao.ABERTO);

        ReclamacaoResponse resposta = service.atualizarStatus(1L, StatusReclamacao.EM_ANDAMENTO, null);

        assertThat(resposta.status()).isEqualTo(StatusReclamacao.EM_ANDAMENTO);
    }

    @Test
    void resolverSemDizerOQueFoiFeitoDaErro() {
        reclamacaoExistente(StatusReclamacao.EM_ANDAMENTO);

        assertThatThrownBy(() -> service.atualizarStatus(1L, StatusReclamacao.RESOLVIDO, "  "))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("descreva o que foi feito");
    }

    @Test
    void naoPodeVoltarStatus() {
        reclamacaoExistente(StatusReclamacao.EM_ANDAMENTO);

        assertThatThrownBy(() -> service.atualizarStatus(1L, StatusReclamacao.ABERTO, null))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("só anda para frente");
    }

    @Test
    void reclamacaoResolvidaNaoPodeMaisMudar() {
        reclamacaoExistente(StatusReclamacao.RESOLVIDO);

        assertThatThrownBy(() -> service.atualizarStatus(1L, StatusReclamacao.RESOLVIDO, "de novo"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já resolvida");
        assertThatThrownBy(() -> service.atualizar(1L, request(null, Canal.ONLINE, Motivo.OUTROS, null, null)))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já resolvida");
    }

    // ------------------------------------------------------------ auxiliares

    private ReclamacaoRequest request(LocalDateTime data, Canal canal, Motivo motivo, Long lojaId, String pedido) {
        return new ReclamacaoRequest(data, "Mariana", "50001", lojaId, canal, motivo, "Detalhe", pedido);
    }

    private Reclamacao reclamacaoExistente(StatusReclamacao status) {
        Reclamacao r = new Reclamacao(AGORA.minusHours(2), "Mariana", Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM);
        r.setLoja(loja);
        r.setStatus(status);
        when(reclamacaoRepository.findById(1L)).thenReturn(Optional.of(r));
        return r;
    }
}
