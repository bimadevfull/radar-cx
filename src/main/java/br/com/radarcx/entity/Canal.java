package br.com.radarcx.entity;

/**
 * Por onde a compra que gerou a reclamação aconteceu.
 * Segue a mesma divisão usada no relatório mensal do SAC.
 */
public enum Canal {

    ONLINE("Online (e-commerce)"),
    PRESENCIAL("Presencial (loja)"),
    IFOOD("iFood"),
    OUTROS("Outros");

    private final String descricao;

    Canal(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    /** Online e iFood são compras feitas à distância: entram no relatório de e-commerce. */
    public boolean isEcommerce() {
        return this == ONLINE || this == IFOOD;
    }
}
