package br.com.radarcx.entity;

/**
 * Motivo da reclamação. Cada motivo já "sabe" o seu grupo,
 * do mesmo jeito que o relatório mensal agrupa os casos.
 * Para criar um motivo novo, basta acrescentar uma linha aqui.
 */
public enum Motivo {

    // Pedido e entrega
    PRODUTO_FALTANDO("Produto faltando no pedido", GrupoMotivo.SEPARACAO_LOGISTICA),
    PRODUTO_TROCADO("Produto trocado no pedido", GrupoMotivo.SEPARACAO_LOGISTICA),
    ATRASO_ENTREGA("Atraso na entrega", GrupoMotivo.SEPARACAO_LOGISTICA),
    MOTORISTA_ENTREGADOR("Entregador", GrupoMotivo.SEPARACAO_LOGISTICA),

    // Qualidade do produto
    QUALIDADE_RUIM("Produto com defeito ou estragado", GrupoMotivo.QUALIDADE_PRODUTO),
    MARCA_PROPRIA("Marca própria", GrupoMotivo.QUALIDADE_PRODUTO),
    FABRICACAO_PROPRIA("Fabricação própria", GrupoMotivo.QUALIDADE_PRODUTO),
    REFRIGERACAO_INEFICAZ("Problema de refrigeração", GrupoMotivo.QUALIDADE_PRODUTO),

    // Atendimento na loja
    FUNCIONARIO_LOJA("Atendimento de funcionário", GrupoMotivo.ATENDIMENTO_LOJA),
    FUNCIONAMENTO_LOJA("Estrutura da loja (filas, caixas)", GrupoMotivo.ATENDIMENTO_LOJA),
    CONTATO_TELEFONICO("Dificuldade de contato com a loja", GrupoMotivo.ATENDIMENTO_LOJA),

    // Pagamento
    COBRANCA_ESTORNO("Cobrança / estorno", GrupoMotivo.COBRANCA_PAGAMENTO),

    // Sistema do e-commerce (não depende de loja)
    NAO_RECEBE_CODIGO("Não recebeu código de acesso", GrupoMotivo.SISTEMA_ECOMMERCE),
    APP_SITE_INSTAVEL("Site ou app com falha", GrupoMotivo.SISTEMA_ECOMMERCE),

    OUTROS("Outros", GrupoMotivo.OUTROS);

    private final String descricao;
    private final GrupoMotivo grupo;

    Motivo(String descricao, GrupoMotivo grupo) {
        this.descricao = descricao;
        this.grupo = grupo;
    }

    /** Falha de sistema (código, app, site): não tem loja nem pedido envolvido. */
    public boolean isSistema() {
        return grupo == GrupoMotivo.SISTEMA_ECOMMERCE;
    }

    public String getDescricao() {
        return descricao;
    }

    public GrupoMotivo getGrupo() {
        return grupo;
    }
}
