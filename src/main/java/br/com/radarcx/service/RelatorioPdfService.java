package br.com.radarcx.service;

import br.com.radarcx.dto.Alerta;
import br.com.radarcx.dto.Contagem;
import br.com.radarcx.dto.EcommerceResponse;
import br.com.radarcx.dto.EvolucaoResponse;
import br.com.radarcx.dto.LojaContagem;
import br.com.radarcx.dto.PainelMensalResponse;
import br.com.radarcx.dto.ReclamacaoResponse;
import br.com.radarcx.dto.ResumoMensalResponse;
import br.com.radarcx.entity.Motivo;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gera os relatórios mensais em PDF com a biblioteca OpenPDF.
 * A estrutura segue o relatório que o SAC montava à mão:
 * capa, resumo, motivos, lojas, evolução, análise e a planilha de reclamações.
 *
 * Os números vêm prontos do IndicadorService: esta classe só "desenha" o documento.
 */
@Service
public class RelatorioPdfService {

    private static final String EMPRESA = "Abimael Supermercados";

    // Paleta do sistema
    private static final Color AZUL = new Color(0x21, 0x55, 0xCD);
    private static final Color AZUL_ESCURO = new Color(0x0F, 0x1B, 0x2D);
    private static final Color LARANJA = new Color(0xE0, 0x7B, 0x14);
    private static final Color CINZA = new Color(0x5B, 0x66, 0x78);
    private static final Color CINZA_CLARO = new Color(0xEE, 0xF1, 0xF5);
    private static final Color BORDA = new Color(0xE3, 0xE8, 0xEF);

    private static final Font F_CAPA_SOBRE = fonte(14, Font.BOLD, new Color(0x9A, 0xAB, 0xC0));
    private static final Font F_CAPA_TITULO = fonte(46, Font.BOLD, Color.WHITE);
    private static final Font F_CAPA_TEXTO = fonte(14, Font.NORMAL, Color.WHITE);
    private static final Font F_SOBRETITULO = fonte(10, Font.BOLD, AZUL);
    private static final Font F_TITULO = fonte(22, Font.BOLD, AZUL_ESCURO);
    private static final Font F_SUBTITULO = fonte(13, Font.BOLD, AZUL_ESCURO);
    private static final Font F_TEXTO = fonte(10.5f, Font.NORMAL, AZUL_ESCURO);
    private static final Font F_PEQUENO = fonte(8.5f, Font.NORMAL, CINZA);
    private static final Font F_CABECALHO = fonte(8.5f, Font.BOLD, CINZA);
    private static final Font F_CELULA = fonte(9, Font.NORMAL, AZUL_ESCURO);
    private static final Font F_CELULA_NEGRITO = fonte(9, Font.BOLD, AZUL_ESCURO);
    private static final Font F_NUMERO = fonte(26, Font.BOLD, AZUL_ESCURO);

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter DATA_COMPLETA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final IndicadorService indicadorService;
    private final ReclamacaoService reclamacaoService;
    private final ResumoMensalService resumoMensalService;
    private final Clock clock;

    public RelatorioPdfService(IndicadorService indicadorService,
                               ReclamacaoService reclamacaoService,
                               ResumoMensalService resumoMensalService,
                               Clock clock) {
        this.indicadorService = indicadorService;
        this.reclamacaoService = reclamacaoService;
        this.resumoMensalService = resumoMensalService;
        this.clock = clock;
    }

    // ================================================================== relatório SAC

    public byte[] gerarSac(int ano, int mes) {
        YearMonth periodo = YearMonth.of(ano, mes);
        PainelMensalResponse p = indicadorService.painel(ano, mes);
        ResumoMensalResponse resumo = resumoMensalService.buscar(ano, mes);
        List<ReclamacaoResponse> reclamacoes = reclamacaoService.listarDoMes(periodo);

        return montar("Relatório SAC", periodo, pdf -> {
            capa(pdf, "RELATÓRIO", "SAC", "Serviço de Atendimento ao Cliente · " + EMPRESA, periodo);

            // ---- Resumo do mês
            pdf.novaPagina("Resumo do mês", "Visão geral de " + p.periodo());
            pdf.add(tabelaNumeros(
                    numero(valorOuTraco(p.totalAtendimentos()), "atendimentos no mês"),
                    numero(p.atendimentosPorDia() == null ? "—" : IndicadorService.fmt(p.atendimentosPorDia()),
                            "atendimentos por dia útil" + (p.diasUteis() == null ? "" : " (" + p.diasUteis() + " dias)")),
                    numero(String.valueOf(p.totalReclamacoes()), "reclamações"
                            + (p.percentualReclamacoes() == null ? "" : " (" + IndicadorService.fmt(p.percentualReclamacoes()) + "% dos atendimentos)")),
                    numero(p.percentualResolvidasMesmoDia() == null ? "—" : IndicadorService.fmt(p.percentualResolvidasMesmoDia()) + "%",
                            "resolvidas no mesmo dia")));

            pdf.subtitulo("Comparação com o mês anterior");
            PdfPTable comparacao = tabela(new float[]{4, 2, 2, 2}, "Canal", "Mês anterior", p.periodo(), "Diferença");
            for (Contagem c : p.porCanal()) {
                linha(comparacao, c.descricao(), n(c.mesAnterior()), n(c.quantidade()), diferenca(c.quantidade(), c.mesAnterior()));
            }
            linhaTotal(comparacao, "Total", n(p.totalMesAnterior()), n(p.totalReclamacoes()),
                    diferenca(p.totalReclamacoes(), p.totalMesAnterior()));
            pdf.add(comparacao);

            pdf.subtitulo("Destaques");
            if (temTexto(resumo.destaques())) {
                pdf.texto(resumo.destaques());
            } else {
                pdf.lista(p.analise().stream().limit(5).toList());
            }

            // ---- Motivos
            pdf.novaPagina("Reclamações por motivo", "O que o cliente reclamou");
            pdf.subtitulo("Por grupo");
            pdf.add(tabelaComBarras(p.porGrupo(), "Grupo", AZUL));
            pdf.subtitulo("Por motivo");
            PdfPTable motivos = tabela(new float[]{5, 1.4f, 1.4f, 1.6f}, "Motivo", "Qtd.", "%", "Mês anterior");
            for (Contagem c : p.porMotivo()) {
                linha(motivos, c.descricao(), n(c.quantidade()), IndicadorService.fmt(c.percentual()) + "%", n(c.mesAnterior()));
            }
            pdf.add(motivos);

            // ---- Lojas
            pdf.novaPagina("Reclamações por loja", "Online e presencial");
            PdfPTable lojas = tabela(new float[]{3, 1.2f, 1.4f, 1.1f, 1.1f, 6}, "Loja", "Online", "Presencial", "Outros", "Total", "Principais motivos");
            for (LojaContagem l : p.porLoja()) {
                linha(lojas, l.loja(), n(l.online()), n(l.presencial()), n(l.outros()), n(l.total()), resumoMotivos(l.motivos()));
            }
            if (p.porLoja().isEmpty()) {
                linhaVazia(lojas, "Nenhuma reclamação com loja no mês.");
            }
            pdf.add(lojas);
            pdf.pequeno("Reclamações sem loja (falha de sistema e \"outros\") não entram nesta tabela.");

            // ---- Evolução
            pdf.novaPagina("Frequência de reclamações", "Evolução mês a mês (últimos 6 meses)");
            List<EvolucaoResponse> series = List.of(
                    indicadorService.evolucao(ano, mes, null, null, 6),
                    indicadorService.evolucao(ano, mes, Motivo.PRODUTO_FALTANDO, null, 6),
                    indicadorService.evolucao(ano, mes, Motivo.QUALIDADE_RUIM, null, 6),
                    indicadorService.evolucao(ano, mes, Motivo.MARCA_PROPRIA, null, 6),
                    indicadorService.evolucao(ano, mes, Motivo.FUNCIONARIO_LOJA, null, 6));
            pdf.add(tabelaEvolucao(series));

            // ---- Análise e ações
            pdf.novaPagina("Análise e ações sugeridas", "Prioridades para o próximo mês");
            pdf.subtitulo("Análise automática dos números");
            pdf.lista(p.analise());
            if (!p.alertas().isEmpty()) {
                pdf.subtitulo("Alertas de repetição (mesma loja e mesmo motivo, " + IndicadorService.LIMITE_ALERTA + " vezes ou mais)");
                pdf.lista(p.alertas().stream().map(Alerta::mensagem).toList());
            }
            pdf.subtitulo("Ações sugeridas");
            pdf.texto(temTexto(resumo.acoesSugeridas()) ? resumo.acoesSugeridas()
                    : "Preencha as ações sugeridas na tela Relatório mensal.");
            if (temTexto(resumo.observacoes())) {
                pdf.subtitulo("Observações");
                pdf.texto(resumo.observacoes());
            }

            // ---- Planilha
            pdf.novaPagina("Planilha de reclamações", p.periodo());
            PdfPTable planilha = tabela(new float[]{0.7f, 1, 2.2f, 1.3f, 2, 1.8f, 3.2f, 3.2f, 1.5f, 1.5f},
                    "Nº", "Data", "Cliente", "Ticket", "Loja", "Canal", "Motivo", "Produto / detalhe", "Pedido", "Status");
            int i = 1;
            for (ReclamacaoResponse r : reclamacoes) {
                linha(planilha, String.format("%02d", i++), r.dataAbertura().format(DATA), r.cliente(), texto(r.ticket()),
                        texto(r.lojaNome()), r.canalDescricao(), r.motivoDescricao(), texto(r.detalhe()),
                        texto(r.numeroPedido()), r.statusDescricao());
            }
            if (reclamacoes.isEmpty()) {
                linhaVazia(planilha, "Nenhuma reclamação no mês.");
            }
            pdf.add(planilha);
        });
    }

    // ================================================================== relatório e-commerce

    public byte[] gerarEcommerce(int ano, int mes) {
        YearMonth periodo = YearMonth.of(ano, mes);
        EcommerceResponse e = indicadorService.ecommerce(ano, mes);

        return montar("Relatório E-commerce", periodo, pdf -> {
            capa(pdf, "RELATÓRIO MENSAL", "E-COMMERCE", "Reclamações de pedidos online · " + EMPRESA, periodo);

            // ---- Resumo
            pdf.novaPagina("Resumo do mês", "Fechamento de " + e.periodo());
            pdf.add(tabelaNumeros(
                    numero(n(e.total()), "total geral"),
                    numero(n(e.pedido()), "reclamação de pedido"),
                    numero(n(e.sistema()), "reclamação de sistema"),
                    numero(n(e.ifood()), "reclamação iFood")));
            pdf.subtitulo("Principais destaques");
            pdf.lista(e.analise());

            pdf.subtitulo("O que significa cada categoria");
            PdfPTable categorias = tabela(new float[]{2, 6}, "Categoria", "O que entra");
            linha(categorias, "Reclamação de pedido", "O que deu errado no pedido em si: item que não veio ou veio errado, entrega fora do horário, produto com problema ou postura de quem entregou.");
            linha(categorias, "Reclamação de sistema", "O cliente não conseguiu usar a loja online: código de verificação que não chegou, site ou aplicativo com falha.");
            linha(categorias, "iFood", "Pedidos feitos por aplicativo de delivery parceiro.");
            pdf.add(categorias);

            // ---- Assuntos
            pdf.novaPagina("Reclamações por assunto", "Pedido e sistema");
            pdf.subtitulo("Reclamação de pedido: " + e.pedido());
            pdf.add(e.assuntosPedido().isEmpty() ? tabelaVazia("Nenhuma no mês.") : tabelaComBarras(e.assuntosPedido(), "Assunto", AZUL));
            pdf.subtitulo("Reclamação de sistema: " + e.sistema());
            pdf.add(e.assuntosSistema().isEmpty() ? tabelaVazia("Nenhuma no mês.") : tabelaComBarras(e.assuntosSistema(), "Assunto", LARANJA));

            // ---- Lojas
            pdf.novaPagina("Reclamações por loja", "Só reclamações de pedido (as de sistema não têm loja)");
            PdfPTable lojas = tabela(new float[]{3, 1.2f, 1.4f, 7}, "Loja", "Total", "%", "Motivos");
            for (LojaContagem l : e.porLoja()) {
                double pct = e.pedido() == 0 ? 0 : l.total() * 100.0 / e.pedido();
                linha(lojas, l.loja(), n(l.total()), IndicadorService.fmt(pct) + "%", resumoMotivos(l.motivos()));
            }
            if (e.porLoja().isEmpty()) {
                linhaVazia(lojas, "Nenhuma reclamação de pedido no mês.");
            }
            pdf.add(lojas);
            long comMaisDeUma = e.porLoja().stream().filter(l -> l.total() > 1).count();
            pdf.pequeno(comMaisDeUma + " loja(s) com mais de 1 reclamação envolvendo produto ou logística.");

            // ---- Ocorrências
            pdf.novaPagina("Ocorrências do mês", e.periodo());
            PdfPTable ocorrencias = tabela(new float[]{0.7f, 1, 2.2f, 1.3f, 1.5f, 2, 5.5f, 2},
                    "Nº", "Data", "Cliente", "Ticket", "Pedido", "Loja", "Observação", "Categoria");
            int i = 1;
            for (ReclamacaoResponse r : e.ocorrencias()) {
                String observacao = r.motivoDescricao() + (temTexto(r.detalhe()) ? " – " + r.detalhe() : "");
                String categoria = switch (r.canal()) {
                    case IFOOD -> "iFood";
                    default -> r.motivo().isSistema() ? "Sistema" : "Pedido";
                };
                linha(ocorrencias, String.format("%02d", i++), r.dataAbertura().format(DATA), r.cliente(), texto(r.ticket()),
                        texto(r.numeroPedido()), texto(r.lojaNome()), observacao, categoria);
            }
            if (e.ocorrencias().isEmpty()) {
                linhaVazia(ocorrencias, "Nenhuma ocorrência no mês.");
            }
            pdf.add(ocorrencias);
        });
    }

    // ================================================================== montagem do documento

    /** O que cada relatório escreve dentro do documento. */
    private interface Conteudo {
        void escrever(Pdf pdf);
    }

    private byte[] montar(String titulo, YearMonth periodo, Conteudo conteudo) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        // A4 deitado, como os slides do relatório original
        Document documento = new Document(PageSize.A4.rotate(), 40, 40, 36, 44);
        try {
            PdfWriter writer = PdfWriter.getInstance(documento, saida);
            String rodape = "Radar CX · " + titulo + " · " + IndicadorService.nomeDoMes(periodo)
                    + " · " + EMPRESA + " (dados fictícios)";
            writer.setPageEvent(new Rodape(rodape));
            documento.open();
            conteudo.escrever(new Pdf(documento, writer));
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível gerar o PDF.", e);
        } finally {
            if (documento.isOpen()) {
                documento.close();
            }
        }
        return saida.toByteArray();
    }

    /** Página de capa com fundo escuro. */
    private void capa(Pdf pdf, String sobretitulo, String titulo, String descricao, YearMonth periodo) {
        PdfContentByte fundo = pdf.writer.getDirectContentUnder();
        Rectangle pagina = pdf.documento.getPageSize();
        fundo.saveState();
        fundo.setColorFill(AZUL_ESCURO);
        fundo.rectangle(0, 0, pagina.getWidth(), pagina.getHeight());
        fundo.fill();
        fundo.restoreState();

        Paragraph espaco = new Paragraph(" ");
        espaco.setSpacingBefore(120);
        pdf.add(espaco);
        pdf.add(new Paragraph(sobretitulo, F_CAPA_SOBRE));
        pdf.add(new Paragraph(titulo, F_CAPA_TITULO));
        Paragraph mesAno = new Paragraph(IndicadorService.nomeDoMes(periodo).toUpperCase(), F_CAPA_TEXTO);
        mesAno.setSpacingBefore(8);
        pdf.add(mesAno);
        pdf.add(new Paragraph(descricao, F_CAPA_TEXTO));
        Paragraph datas = new Paragraph("Período: " + periodo.atDay(1).format(DATA_COMPLETA) + " a "
                + periodo.atEndOfMonth().format(DATA_COMPLETA) + " · Gerado em "
                + LocalDateTime.now(clock).format(DATA_HORA), F_CAPA_SOBRE);
        datas.setSpacingBefore(24);
        pdf.add(datas);
    }

    /** Pequeno "ajudante" que guarda o documento e esconde os try/catch do OpenPDF. */
    private static final class Pdf {
        private final Document documento;
        private final PdfWriter writer;

        Pdf(Document documento, PdfWriter writer) {
            this.documento = documento;
            this.writer = writer;
        }

        void add(Element elemento) {
            try {
                documento.add(elemento);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        void novaPagina(String titulo, String sobretitulo) {
            documento.newPage();
            add(new Paragraph(sobretitulo.toUpperCase(), F_SOBRETITULO));
            Paragraph p = new Paragraph(titulo, F_TITULO);
            p.setSpacingAfter(14);
            add(p);
        }

        void subtitulo(String texto) {
            Paragraph p = new Paragraph(texto, F_SUBTITULO);
            p.setSpacingBefore(14);
            p.setSpacingAfter(6);
            add(p);
        }

        void texto(String texto) {
            Paragraph p = new Paragraph(texto, F_TEXTO);
            p.setLeading(15);
            add(p);
        }

        void pequeno(String texto) {
            Paragraph p = new Paragraph(texto, F_PEQUENO);
            p.setSpacingBefore(6);
            add(p);
        }

        void lista(List<String> itens) {
            for (String item : itens) {
                Paragraph p = new Paragraph("•  " + item, F_TEXTO);
                p.setLeading(15);
                p.setSpacingAfter(3);
                add(p);
            }
        }
    }

    /** Rodapé com o nome do relatório e o número da página. */
    private static final class Rodape extends PdfPageEventHelper {
        private final String texto;

        Rodape(String texto) {
            this.texto = texto;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_LEFT,
                    new Phrase(texto, F_PEQUENO), document.left(), 24, 0);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), F_PEQUENO), document.right(), 24, 0);
        }
    }

    // ================================================================== tabelas

    private static PdfPTable tabela(float[] larguras, String... cabecalhos) {
        PdfPTable t = new PdfPTable(larguras);
        t.setWidthPercentage(100);
        t.setHeaderRows(1); // repete o cabeçalho se a tabela quebrar de página
        for (String c : cabecalhos) {
            PdfPCell cel = new PdfPCell(new Phrase(c, F_CABECALHO));
            cel.setBorder(Rectangle.BOTTOM);
            cel.setBorderColor(BORDA);
            cel.setPadding(6);
            t.addCell(cel);
        }
        return t;
    }

    private static void linha(PdfPTable t, String... valores) {
        for (String v : valores) {
            t.addCell(celula(v, F_CELULA));
        }
    }

    private static void linhaTotal(PdfPTable t, String... valores) {
        for (String v : valores) {
            PdfPCell cel = celula(v, F_CELULA_NEGRITO);
            cel.setBackgroundColor(CINZA_CLARO);
            t.addCell(cel);
        }
    }

    private static void linhaVazia(PdfPTable t, String mensagem) {
        PdfPCell cel = celula(mensagem, F_PEQUENO);
        cel.setColspan(t.getNumberOfColumns());
        t.addCell(cel);
    }

    private static PdfPTable tabelaVazia(String mensagem) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        t.addCell(celula(mensagem, F_PEQUENO));
        return t;
    }

    private static PdfPCell celula(String texto, Font fonte) {
        PdfPCell cel = new PdfPCell(new Phrase(texto == null ? "" : texto, fonte));
        cel.setBorder(Rectangle.BOTTOM);
        cel.setBorderColor(BORDA);
        cel.setPadding(5);
        cel.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return cel;
    }

    /** Linha de números grandes (os "cartões" do resumo). */
    private static PdfPTable tabelaNumeros(PdfPCell... cartoes) {
        PdfPTable t = new PdfPTable(cartoes.length);
        t.setWidthPercentage(100);
        for (PdfPCell c : cartoes) {
            t.addCell(c);
        }
        return t;
    }

    private static PdfPCell numero(String valor, String rotulo) {
        PdfPCell cel = new PdfPCell();
        cel.setBorder(Rectangle.LEFT);
        cel.setBorderColor(AZUL);
        cel.setBorderWidth(3);
        cel.setPadding(10);
        cel.addElement(new Paragraph(valor, F_NUMERO));
        cel.addElement(new Paragraph(rotulo, F_PEQUENO));
        return cel;
    }

    /** Tabela com uma barra horizontal desenhada para cada linha: um "gráfico" simples dentro do PDF. */
    private static PdfPTable tabelaComBarras(List<Contagem> contagens, String rotulo, Color cor) {
        PdfPTable t = tabela(new float[]{4, 1, 1.2f, 5}, rotulo, "Qtd.", "%", "");
        double maior = contagens.stream().mapToLong(Contagem::quantidade).max().orElse(1);
        for (Contagem c : contagens) {
            linha(t, c.descricao(), n(c.quantidade()), IndicadorService.fmt(c.percentual()) + "%");
            PdfPCell celBarra = celula("", F_CELULA);
            celBarra.addElement(barra(c.quantidade() / maior, cor));
            t.addCell(celBarra);
        }
        return t;
    }

    private static PdfPTable barra(double proporcao, Color cor) {
        float cheio = (float) Math.max(1, Math.min(99, proporcao * 100));
        PdfPTable b = new PdfPTable(new float[]{cheio, 100 - cheio});
        b.setWidthPercentage(100);
        PdfPCell parteCheia = new PdfPCell(new Phrase(" ", F_PEQUENO));
        parteCheia.setBackgroundColor(cor);
        parteCheia.setBorder(Rectangle.NO_BORDER);
        parteCheia.setFixedHeight(9);
        PdfPCell parteVazia = new PdfPCell(new Phrase(" ", F_PEQUENO));
        parteVazia.setBorder(Rectangle.NO_BORDER);
        parteVazia.setFixedHeight(9);
        b.addCell(parteCheia);
        b.addCell(parteVazia);
        return b;
    }

    private static PdfPTable tabelaEvolucao(List<EvolucaoResponse> series) {
        List<String> meses = series.getFirst().meses();
        float[] larguras = new float[meses.size() + 1];
        larguras[0] = 4;
        for (int i = 1; i < larguras.length; i++) {
            larguras[i] = 1;
        }
        String[] cabecalhos = new String[meses.size() + 1];
        cabecalhos[0] = "Indicador";
        for (int i = 0; i < meses.size(); i++) {
            cabecalhos[i + 1] = meses.get(i);
        }
        PdfPTable t = tabela(larguras, cabecalhos);
        for (EvolucaoResponse s : series) {
            String[] valores = new String[meses.size() + 1];
            valores[0] = s.titulo();
            for (int i = 0; i < s.quantidades().size(); i++) {
                valores[i + 1] = n(s.quantidades().get(i));
            }
            if (s == series.getFirst()) {
                linhaTotal(t, valores);
            } else {
                linha(t, valores);
            }
        }
        return t;
    }

    // ================================================================== textos

    /** "2 Produto faltando no pedido · 1 Atraso na entrega" (até 3 motivos) */
    private static String resumoMotivos(List<Contagem> motivos) {
        return motivos.stream().limit(3)
                .map(c -> c.quantidade() + " " + c.descricao())
                .collect(Collectors.joining(" · "));
    }

    private static String diferenca(long atual, long anterior) {
        long d = atual - anterior;
        return d == 0 ? "=" : (d > 0 ? "+" : "") + d;
    }

    private static String n(long valor) {
        return String.valueOf(valor);
    }

    private static String valorOuTraco(Integer valor) {
        return valor == null ? "—" : String.valueOf(valor);
    }

    private static String texto(String valor) {
        return valor == null ? "—" : valor;
    }

    private static boolean temTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private static Font fonte(float tamanho, int estilo, Color cor) {
        return new Font(Font.HELVETICA, tamanho, estilo, cor);
    }
}
