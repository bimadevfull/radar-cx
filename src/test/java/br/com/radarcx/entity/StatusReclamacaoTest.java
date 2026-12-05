package br.com.radarcx.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StatusReclamacaoTest {

    @Test
    void abertoPodeIrParaEmAndamentoOuDiretoParaResolvido() {
        assertThat(StatusReclamacao.ABERTO.podeAvancarPara(StatusReclamacao.EM_ANDAMENTO)).isTrue();
        assertThat(StatusReclamacao.ABERTO.podeAvancarPara(StatusReclamacao.RESOLVIDO)).isTrue();
    }

    @Test
    void emAndamentoPodeIrParaResolvido() {
        assertThat(StatusReclamacao.EM_ANDAMENTO.podeAvancarPara(StatusReclamacao.RESOLVIDO)).isTrue();
    }

    @Test
    void naoPodeVoltarNemFicarNoMesmoStatus() {
        assertThat(StatusReclamacao.EM_ANDAMENTO.podeAvancarPara(StatusReclamacao.ABERTO)).isFalse();
        assertThat(StatusReclamacao.RESOLVIDO.podeAvancarPara(StatusReclamacao.EM_ANDAMENTO)).isFalse();
        assertThat(StatusReclamacao.ABERTO.podeAvancarPara(StatusReclamacao.ABERTO)).isFalse();
        assertThat(StatusReclamacao.ABERTO.podeAvancarPara(null)).isFalse();
    }
}
