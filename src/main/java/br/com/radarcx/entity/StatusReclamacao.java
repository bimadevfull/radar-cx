package br.com.radarcx.entity;

/**
 * Situação da reclamação: ABERTO -> EM_ANDAMENTO -> RESOLVIDO.
 *
 * No SAC quase tudo é resolvido na hora, então dá para ir de ABERTO direto
 * para RESOLVIDO. EM_ANDAMENTO é para o que precisa ser apurado
 * (ex.: pedido do e-commerce, reclamação de funcionário).
 * Só se anda para frente: não dá para voltar, e RESOLVIDO é final.
 */
public enum StatusReclamacao {

    ABERTO("Aberto"),
    EM_ANDAMENTO("Em andamento"),
    RESOLVIDO("Resolvido");

    private final String descricao;

    StatusReclamacao(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** A ordem do enum é a ordem do fluxo: só pode ir para uma etapa que vem depois. */
    public boolean podeAvancarPara(StatusReclamacao novo) {
        return novo != null && novo.ordinal() > this.ordinal();
    }
}
