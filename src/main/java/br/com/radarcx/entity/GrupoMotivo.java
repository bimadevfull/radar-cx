package br.com.radarcx.entity;

/**
 * Agrupa os motivos parecidos. É o que o relatório mostra em "por grupo":
 * fica fácil ver se o problema é de logística, de produto, de loja...
 */
public enum GrupoMotivo {

    SEPARACAO_LOGISTICA("Pedido e entrega"),
    QUALIDADE_PRODUTO("Qualidade do produto"),
    ATENDIMENTO_LOJA("Atendimento na loja"),
    COBRANCA_PAGAMENTO("Pagamento"),
    SISTEMA_ECOMMERCE("Plataforma online"),
    OUTROS("Outros");

    private final String descricao;

    GrupoMotivo(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
