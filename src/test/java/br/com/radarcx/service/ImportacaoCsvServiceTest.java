package br.com.radarcx.service;

import br.com.radarcx.dto.ImportacaoResponse;
import br.com.radarcx.dto.ReclamacaoRequest;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.repository.LojaRepository;
import br.com.radarcx.repository.ReclamacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportacaoCsvServiceTest {

    @Mock
    private ReclamacaoService reclamacaoService;

    @Mock
    private ReclamacaoRepository reclamacaoRepository;

    @Mock
    private LojaRepository lojaRepository;

    private ImportacaoCsvService service;

    @BeforeEach
    void configurar() {
        service = new ImportacaoCsvService(reclamacaoService, reclamacaoRepository, lojaRepository);
    }

    @Test
    void entendeMotivoECanalEscritosDeJeitosDiferentes() {
        assertThat(service.converterMotivo("Produto faltando no pedido")).isEqualTo(Motivo.PRODUTO_FALTANDO);
        assertThat(service.converterMotivo("PRODUTO_FALTANDO")).isEqualTo(Motivo.PRODUTO_FALTANDO);
        assertThat(service.converterMotivo("entregador")).isEqualTo(Motivo.MOTORISTA_ENTREGADOR);
        assertThat(service.converterCanal("Online")).isEqualTo(Canal.ONLINE);
        assertThat(service.converterCanal("presencial")).isEqualTo(Canal.PRESENCIAL);
        assertThat(service.converterCanal("iFood")).isEqualTo(Canal.IFOOD);
    }

    @Test
    void converteUmaLinhaDaPlanilha() {
        ReclamacaoRequest r = service.converterLinha("03/11/2026;Ana;60001;E-commerce;Online;Não recebeu código de acesso;SMS;");

        assertThat(r.dataAbertura()).isEqualTo(LocalDateTime.of(2026, 11, 3, 9, 0));
        assertThat(r.cliente()).isEqualTo("Ana");
        assertThat(r.lojaId()).isNull();
        assertThat(r.motivo()).isEqualTo(Motivo.NAO_RECEBE_CODIGO);
        assertThat(r.numeroPedido()).isNull();
    }

    @Test
    void lojaQueNaoExisteViraErroDaLinha() {
        when(lojaRepository.findByNomeIgnoreCase("Lua")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.converterLinha("03/11/2026;Ana;1;Lua;Presencial;Outros;;"))
                .hasMessageContaining("não cadastrada");
    }

    @Test
    void pulaCabecalhoIgnoraTicketRepetidoEJuntaOsErros() {
        // Começa com o BOM que o Excel coloca em arquivos "CSV UTF-8"
        String csv = "\uFEFF" + """
                data;cliente;ticket;loja;canal;motivo;detalhe;pedido
                03/11/2026;Ana;111;;Online;Não recebeu código de acesso;;
                04/11/2026;Bruno;222;;Online;Não recebeu código de acesso;;
                05/11/2026;Carla;333;;Online;Motivo que não existe;;
                """;
        when(reclamacaoRepository.existsByTicket("111")).thenReturn(false);
        when(reclamacaoRepository.existsByTicket("222")).thenReturn(true);

        ImportacaoResponse resultado = service.importar(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertThat(resultado.importadas()).isEqualTo(1);
        assertThat(resultado.ignoradas()).isEqualTo(1);
        assertThat(resultado.erros()).singleElement().asString().startsWith("Linha 4");
        verify(reclamacaoService, times(1)).criar(any(ReclamacaoRequest.class));
    }
}
