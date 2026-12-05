package br.com.radarcx.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReclamacaoTest {

    private final LocalDateTime abertura = LocalDateTime.of(2026, 11, 10, 9, 0);

    @Test
    void novaReclamacaoComecaAberta() {
        Reclamacao r = new Reclamacao(abertura, "Ana", Canal.ONLINE, Motivo.PRODUTO_FALTANDO);
        assertThat(r.getStatus()).isEqualTo(StatusReclamacao.ABERTO);
        assertThat(r.isResolvida()).isFalse();
    }

    @Test
    void resolvidaNoMesmoDiaQuandoDataDeResolucaoEhODiaDaAbertura() {
        Reclamacao r = resolvida(abertura.plusHours(3));
        assertThat(r.isResolvidaNoMesmoDia()).isTrue();
    }

    @Test
    void naoContaComoMesmoDiaQuandoResolveuDepois() {
        Reclamacao r = resolvida(abertura.plusDays(1));
        assertThat(r.isResolvidaNoMesmoDia()).isFalse();
    }

    @Test
    void motivoDeSistemaPertenceAoGrupoSistema() {
        assertThat(Motivo.NAO_RECEBE_CODIGO.isSistema()).isTrue();
        assertThat(Motivo.PRODUTO_FALTANDO.isSistema()).isFalse();
        assertThat(Motivo.PRODUTO_FALTANDO.getGrupo()).isEqualTo(GrupoMotivo.SEPARACAO_LOGISTICA);
    }

    private Reclamacao resolvida(LocalDateTime quando) {
        Reclamacao r = new Reclamacao(abertura, "Ana", Canal.PRESENCIAL, Motivo.QUALIDADE_RUIM);
        r.setStatus(StatusReclamacao.RESOLVIDO);
        r.setDataResolucao(quando);
        return r;
    }
}
