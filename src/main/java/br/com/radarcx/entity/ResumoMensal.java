package br.com.radarcx.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * O que o sistema NÃO consegue calcular sozinho no fechamento do mês:
 * o total de atendimentos do chatbot (vem do consolidado do Blip),
 * os dias úteis e os textos que o CX escreve (destaques e ações).
 */
@Entity
@Table(name = "resumos_mensais", uniqueConstraints = @UniqueConstraint(columnNames = {"ano", "mes"}))
public class ResumoMensal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int ano;

    @Column(nullable = false)
    private int mes;

    private Integer totalAtendimentos;

    private Integer diasUteis;

    @Column(length = 2000)
    private String destaques;

    @Column(length = 3000)
    private String acoesSugeridas;

    // Ex.: qualquer informação do mês que não entra na contagem
    @Column(length = 2000)
    private String observacoes;

    protected ResumoMensal() {
    }

    public ResumoMensal(int ano, int mes) {
        this.ano = ano;
        this.mes = mes;
    }

    public Long getId() {
        return id;
    }

    public int getAno() {
        return ano;
    }

    public int getMes() {
        return mes;
    }

    public Integer getTotalAtendimentos() {
        return totalAtendimentos;
    }

    public void setTotalAtendimentos(Integer totalAtendimentos) {
        this.totalAtendimentos = totalAtendimentos;
    }

    public Integer getDiasUteis() {
        return diasUteis;
    }

    public void setDiasUteis(Integer diasUteis) {
        this.diasUteis = diasUteis;
    }

    public String getDestaques() {
        return destaques;
    }

    public void setDestaques(String destaques) {
        this.destaques = destaques;
    }

    public String getAcoesSugeridas() {
        return acoesSugeridas;
    }

    public void setAcoesSugeridas(String acoesSugeridas) {
        this.acoesSugeridas = acoesSugeridas;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}
