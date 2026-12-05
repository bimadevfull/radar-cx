package br.com.radarcx.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Uma reclamação registrada pelo SAC (normalmente vinda do chatbot).
 * Os campos são os mesmos da planilha do relatório mensal.
 */
@Entity
@Table(name = "reclamacoes")
public class Reclamacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime dataAbertura;

    @Column(nullable = false, length = 80)
    private String cliente;

    // Número do ticket no chatbot
    @Column(length = 30)
    private String ticket;

    // Pode ser nula: falha de sistema ou "outros" não têm loja
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loja_id")
    private Loja loja;

    // EnumType.STRING grava "ONLINE" no banco em vez de 0, 1, 2... (mais seguro)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Canal canal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Motivo motivo;

    // Produto ou observação: "Arroz 5 kg", "Preço da gôndola diferente do caixa"...
    @Column(length = 500)
    private String detalhe;

    @Column(length = 30)
    private String numeroPedido;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusReclamacao status;

    // O que foi feito para resolver (obrigatório ao resolver)
    @Column(length = 1000)
    private String resolucao;

    private LocalDateTime dataResolucao;

    protected Reclamacao() {
    }

    public Reclamacao(LocalDateTime dataAbertura, String cliente, Canal canal, Motivo motivo) {
        this.dataAbertura = dataAbertura;
        this.cliente = cliente;
        this.canal = canal;
        this.motivo = motivo;
        this.status = StatusReclamacao.ABERTO;
    }

    public boolean isResolvida() {
        return status == StatusReclamacao.RESOLVIDO;
    }

    /** O SAC resolve na hora: este indicador mostra se isso está acontecendo. */
    public boolean isResolvidaNoMesmoDia() {
        return isResolvida() && dataResolucao != null
                && dataResolucao.toLocalDate().equals(dataAbertura.toLocalDate());
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getDataAbertura() {
        return dataAbertura;
    }

    public void setDataAbertura(LocalDateTime dataAbertura) {
        this.dataAbertura = dataAbertura;
    }

    public String getCliente() {
        return cliente;
    }

    public void setCliente(String cliente) {
        this.cliente = cliente;
    }

    public String getTicket() {
        return ticket;
    }

    public void setTicket(String ticket) {
        this.ticket = ticket;
    }

    public Loja getLoja() {
        return loja;
    }

    public void setLoja(Loja loja) {
        this.loja = loja;
    }

    public Canal getCanal() {
        return canal;
    }

    public void setCanal(Canal canal) {
        this.canal = canal;
    }

    public Motivo getMotivo() {
        return motivo;
    }

    public void setMotivo(Motivo motivo) {
        this.motivo = motivo;
    }

    public String getDetalhe() {
        return detalhe;
    }

    public void setDetalhe(String detalhe) {
        this.detalhe = detalhe;
    }

    public String getNumeroPedido() {
        return numeroPedido;
    }

    public void setNumeroPedido(String numeroPedido) {
        this.numeroPedido = numeroPedido;
    }

    public StatusReclamacao getStatus() {
        return status;
    }

    public void setStatus(StatusReclamacao status) {
        this.status = status;
    }

    public String getResolucao() {
        return resolucao;
    }

    public void setResolucao(String resolucao) {
        this.resolucao = resolucao;
    }

    public LocalDateTime getDataResolucao() {
        return dataResolucao;
    }

    public void setDataResolucao(LocalDateTime dataResolucao) {
        this.dataResolucao = dataResolucao;
    }
}
