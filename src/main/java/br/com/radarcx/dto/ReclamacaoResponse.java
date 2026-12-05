package br.com.radarcx.dto;

import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.GrupoMotivo;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.StatusReclamacao;

import java.time.LocalDateTime;

/**
 * O que a API devolve sobre uma reclamação. Já vem com as descrições
 * prontas ("Produto faltando no pedido") para a tela só exibir.
 */
public record ReclamacaoResponse(
        Long id,
        LocalDateTime dataAbertura,
        String cliente,
        String ticket,
        Long lojaId,
        String lojaNome,
        Canal canal,
        String canalDescricao,
        Motivo motivo,
        String motivoDescricao,
        GrupoMotivo grupo,
        String grupoDescricao,
        String detalhe,
        String numeroPedido,
        StatusReclamacao status,
        String statusDescricao,
        String resolucao,
        LocalDateTime dataResolucao
) {

    public static ReclamacaoResponse de(Reclamacao r) {
        return new ReclamacaoResponse(
                r.getId(),
                r.getDataAbertura(),
                r.getCliente(),
                r.getTicket(),
                r.getLoja() != null ? r.getLoja().getId() : null,
                r.getLoja() != null ? r.getLoja().getNome() : null,
                r.getCanal(),
                r.getCanal().getDescricao(),
                r.getMotivo(),
                r.getMotivo().getDescricao(),
                r.getMotivo().getGrupo(),
                r.getMotivo().getGrupo().getDescricao(),
                r.getDetalhe(),
                r.getNumeroPedido(),
                r.getStatus(),
                r.getStatus().getDescricao(),
                r.getResolucao(),
                r.getDataResolucao()
        );
    }
}
