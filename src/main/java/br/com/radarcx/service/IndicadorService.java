package br.com.radarcx.service;

import br.com.radarcx.config.InicioOperacao;
import br.com.radarcx.dto.Alerta;
import br.com.radarcx.dto.Contagem;
import br.com.radarcx.dto.EcommerceResponse;
import br.com.radarcx.dto.EvolucaoResponse;
import br.com.radarcx.dto.LojaContagem;
import br.com.radarcx.dto.PainelMensalResponse;
import br.com.radarcx.dto.ReclamacaoResponse;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.GrupoMotivo;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.ResumoMensal;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.repository.ReclamacaoRepository;
import br.com.radarcx.repository.ResumoMensalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Calcula os números dos relatórios (o que antes era contado à mão)
 * e escreve frases de análise a partir deles.
 *
 * Decisão de projeto: buscamos as reclamações do mês uma vez e contamos com Streams do Java.
 * Para o volume de um SAC (dezenas ou centenas por mês) isso é rápido, fácil de ler e de testar.
 * Com milhões de linhas, o certo seria fazer GROUP BY no banco.
 */
@Service
public class IndicadorService {

    /** A partir de quantas reclamações iguais (mesma loja + mesmo motivo) no mês o sistema alerta. */
    public static final int LIMITE_ALERTA = 3;

    private static final Locale PT_BR = Locale.of("pt", "BR");

    private final ReclamacaoRepository reclamacaoRepository;
    private final ResumoMensalRepository resumoMensalRepository;
    private final Clock clock;
    private final InicioOperacao inicioOperacao;

    @Autowired
    public IndicadorService(ReclamacaoRepository reclamacaoRepository,
                            ResumoMensalRepository resumoMensalRepository,
                            Clock clock,
                            InicioOperacao inicioOperacao) {
        this.reclamacaoRepository = reclamacaoRepository;
        this.resumoMensalRepository = resumoMensalRepository;
        this.clock = clock;
        this.inicioOperacao = inicioOperacao;
    }

    /** Sem mês de início (usado nos testes). */
    public IndicadorService(ReclamacaoRepository reclamacaoRepository,
                            ResumoMensalRepository resumoMensalRepository, Clock clock) {
        this(reclamacaoRepository, resumoMensalRepository, clock, InicioOperacao.semLimite());
    }

    // ================================================================== relatório SAC

    @Transactional(readOnly = true)
    public PainelMensalResponse painel(Integer ano, Integer mes) {
        YearMonth periodo = periodoOuAtual(ano, mes);
        List<Reclamacao> doMes = buscarDoMes(periodo);
        List<Reclamacao> doMesAnterior = buscarDoMes(periodo.minusMonths(1));

        // Volume do chatbot: vem do fechamento mensal preenchido pelo CX
        Optional<ResumoMensal> resumo = resumoMensalRepository.findByAnoAndMes(periodo.getYear(), periodo.getMonthValue());
        Integer totalAtendimentos = resumo.map(ResumoMensal::getTotalAtendimentos).orElse(null);
        Integer diasUteis = resumo.map(ResumoMensal::getDiasUteis).orElse(null);
        Double porDia = (totalAtendimentos != null && diasUteis != null && diasUteis > 0)
                ? arredondar((double) totalAtendimentos / diasUteis) : null;
        Double percentualReclamacoes = (totalAtendimentos != null && totalAtendimentos > 0)
                ? arredondar(doMes.size() * 100.0 / totalAtendimentos) : null;

        List<Reclamacao> resolvidas = doMes.stream().filter(Reclamacao::isResolvida).toList();
        Double mesmoDia = resolvidas.isEmpty() ? null
                : arredondar(resolvidas.stream().filter(Reclamacao::isResolvidaNoMesmoDia).count() * 100.0 / resolvidas.size());

        List<Contagem> porCanal = contarPorCanal(doMes, doMesAnterior);
        List<Contagem> porGrupo = contarPorGrupo(doMes, doMesAnterior);
        List<Contagem> porMotivo = contarPorMotivo(doMes, doMesAnterior);
        List<LojaContagem> porLoja = contarPorLoja(doMes);
        List<Alerta> alertas = alertas(doMes);
        long abertas = contarStatus(doMes, StatusReclamacao.ABERTO);
        long emAndamento = contarStatus(doMes, StatusReclamacao.EM_ANDAMENTO);

        List<String> analise = analisarSac(nomeDoMes(periodo), doMes.size(), doMesAnterior.size(), totalAtendimentos,
                porCanal, porGrupo, porMotivo, porLoja, alertas, mesmoDia, abertas + emAndamento);

        return new PainelMensalResponse(
                periodo.getYear(), periodo.getMonthValue(), nomeDoMes(periodo),
                totalAtendimentos, diasUteis, porDia, percentualReclamacoes,
                doMes.size(), doMesAnterior.size(),
                abertas, emAndamento, resolvidas.size(), mesmoDia,
                porCanal, porGrupo, porMotivo, porLoja, alertas, analise);
    }

    // ================================================================== relatório e-commerce

    @Transactional(readOnly = true)
    public EcommerceResponse ecommerce(Integer ano, Integer mes) {
        YearMonth periodo = periodoOuAtual(ano, mes);
        Predicate<Reclamacao> ehEcommerce = r -> r.getCanal().isEcommerce();
        List<Reclamacao> doMes = buscarDoMes(periodo).stream().filter(ehEcommerce).toList();
        long totalAnterior = buscarDoMes(periodo.minusMonths(1)).stream().filter(ehEcommerce).count();

        // Pedido = entrega, mercadoria ou entregador. Sistema = código, app, site. iFood à parte.
        List<Reclamacao> pedido = doMes.stream()
                .filter(r -> r.getCanal() == Canal.ONLINE && !r.getMotivo().isSistema()).toList();
        List<Reclamacao> sistema = doMes.stream()
                .filter(r -> r.getCanal() == Canal.ONLINE && r.getMotivo().isSistema()).toList();
        long ifood = doMes.stream().filter(r -> r.getCanal() == Canal.IFOOD).count();

        List<Contagem> assuntosPedido = contarPorMotivo(pedido, List.of());
        List<Contagem> assuntosSistema = contarPorMotivo(sistema, List.of());
        List<LojaContagem> porLoja = contarPorLoja(pedido);

        List<String> analise = analisarEcommerce(doMes.size(), totalAnterior, pedido.size(), sistema.size(), ifood,
                assuntosPedido, porLoja);

        return new EcommerceResponse(
                periodo.getYear(), periodo.getMonthValue(), nomeDoMes(periodo),
                doMes.size(), pedido.size(), sistema.size(), ifood, totalAnterior,
                assuntosPedido, assuntosSistema, porLoja, analise,
                doMes.stream().map(ReclamacaoResponse::de).toList());
    }

    // ================================================================== evolução mês a mês

    /**
     * Quantidade mês a mês dos últimos N meses (terminando no mês informado).
     * Com motivo: só aquele motivo. Com grupo: só aquele grupo. Sem nenhum: total.
     */
    @Transactional(readOnly = true)
    public EvolucaoResponse evolucao(Integer ano, Integer mes, Motivo motivo, GrupoMotivo grupo, int meses) {
        YearMonth fim = periodoOuAtual(ano, mes);
        int quantidadeMeses = Math.clamp(meses, 2, 12);
        YearMonth inicio = fim.minusMonths(quantidadeMeses - 1L);
        // Não mostra meses antes do início do sistema (eles estão nos relatórios antigos)
        YearMonth inicioSistema = inicioOperacao.mes().orElse(inicio);
        if (inicio.isBefore(inicioSistema) && !inicioSistema.isAfter(fim)) {
            inicio = inicioSistema;
        }

        Predicate<Reclamacao> filtro = r -> true;
        String titulo = "Total de reclamações";
        if (motivo != null) {
            filtro = r -> r.getMotivo() == motivo;
            titulo = motivo.getDescricao();
        } else if (grupo != null) {
            filtro = r -> r.getMotivo().getGrupo() == grupo;
            titulo = grupo.getDescricao();
        }

        // Uma única consulta para o período inteiro; depois separamos por mês
        List<Reclamacao> periodo = reclamacaoRepository
                .findByDataAberturaGreaterThanEqualAndDataAberturaLessThanOrderByDataAberturaAsc(
                        inicio.atDay(1).atStartOfDay(), fim.plusMonths(1).atDay(1).atStartOfDay());
        Map<YearMonth, Long> porMes = periodo.stream().filter(filtro)
                .collect(Collectors.groupingBy(r -> YearMonth.from(r.getDataAbertura()), Collectors.counting()));

        List<String> rotulos = new ArrayList<>();
        List<Long> quantidades = new ArrayList<>();
        for (YearMonth m = inicio; !m.isAfter(fim); m = m.plusMonths(1)) {
            rotulos.add(nomeCurto(m));
            quantidades.add(porMes.getOrDefault(m, 0L));
        }
        return new EvolucaoResponse(titulo, rotulos, quantidades);
    }

    // ================================================================== frases de análise

    /** Transforma os números do mês em frases curtas, como as do bloco "Destaques" do relatório. */
    List<String> analisarSac(String periodo, long total, long totalAnterior, Integer atendimentos,
                             List<Contagem> porCanal, List<Contagem> porGrupo, List<Contagem> porMotivo,
                             List<LojaContagem> porLoja, List<Alerta> alertas, Double mesmoDia, long pendentes) {
        List<String> frases = new ArrayList<>();
        if (total == 0) {
            frases.add("Nenhuma reclamação registrada em " + periodo + ".");
            return frases;
        }

        frases.add(fraseComparacao(total, totalAnterior));
        if (atendimentos != null && atendimentos > 0) {
            frases.add("As reclamações representam %s%% dos %d atendimentos do chatbot."
                    .formatted(fmt(total * 100.0 / atendimentos), atendimentos));
        }

        Contagem motivo = porMotivo.getFirst();
        frases.add("\"%s\" lidera: %d de %d reclamações (%s%%)."
                .formatted(motivo.descricao(), motivo.quantidade(), total, fmt(motivo.percentual())));

        Contagem grupo = porGrupo.getFirst();
        frases.add("O grupo \"%s\" concentra %s%% dos casos.".formatted(grupo.descricao(), fmt(grupo.percentual())));

        long online = somarCanais(porCanal, Canal.ONLINE, Canal.IFOOD);
        long presencial = somarCanais(porCanal, Canal.PRESENCIAL);
        frases.add("Compras online/iFood respondem por %s%% e compras na loja por %s%%."
                .formatted(fmt(online * 100.0 / total), fmt(presencial * 100.0 / total)));

        if (porLoja.size() >= 2) {
            LojaContagem l1 = porLoja.get(0);
            LojaContagem l2 = porLoja.get(1);
            long soma = l1.total() + l2.total();
            frases.add("%s (%d) e %s (%d) somam %d das %d reclamações (%s%%)."
                    .formatted(l1.loja(), l1.total(), l2.loja(), l2.total(), soma, total, fmt(soma * 100.0 / total)));
        }

        // Motivo que mais subiu em relação ao mês anterior (só se a diferença for relevante)
        porMotivo.stream()
                .filter(c -> c.quantidade() - c.mesAnterior() >= 2)
                .max(Comparator.comparingLong(c -> c.quantidade() - c.mesAnterior()))
                .ifPresent(c -> frases.add("Atenção: \"%s\" subiu de %d para %d em relação ao mês anterior."
                        .formatted(c.descricao(), c.mesAnterior(), c.quantidade())));

        if (!alertas.isEmpty()) {
            frases.add("Padrão repetido: " + alertas.getFirst().mensagem());
        }
        if (mesmoDia != null) {
            frases.add("%s%% das reclamações resolvidas foram resolvidas no mesmo dia.".formatted(fmt(mesmoDia)));
        }
        if (pendentes > 0) {
            frases.add("Ainda há %d reclamação(ões) aberta(s) ou em andamento neste mês.".formatted(pendentes));
        }
        return frases;
    }

    List<String> analisarEcommerce(long total, long totalAnterior, long pedido, long sistema, long ifood,
                                   List<Contagem> assuntosPedido, List<LojaContagem> porLoja) {
        List<String> frases = new ArrayList<>();
        if (total == 0) {
            frases.add("Nenhuma reclamação de e-commerce no período.");
            return frases;
        }
        frases.add(fraseComparacao(total, totalAnterior));
        frases.add("%d de pedido (entrega, mercadoria, entregador), %d de sistema e %d do iFood."
                .formatted(pedido, sistema, ifood));

        if (!assuntosPedido.isEmpty()) {
            Contagem principal = assuntosPedido.getFirst();
            frases.add("\"%s\" é o principal motivo: %d de %d reclamações de pedido (%s%%)."
                    .formatted(principal.descricao(), principal.quantidade(), pedido, fmt(principal.percentual())));
        }
        if (!porLoja.isEmpty()) {
            LojaContagem loja = porLoja.getFirst();
            frases.add("A loja %s concentra %d reclamações de pedido (%s%%)."
                    .formatted(loja.loja(), loja.total(), fmt(loja.total() * 100.0 / pedido)));
        }
        long lojasComMaisDeUma = porLoja.stream().filter(l -> l.total() > 1).count();
        if (lojasComMaisDeUma > 0) {
            frases.add("%d loja(s) tiveram mais de 1 reclamação de pedido no mês.".formatted(lojasComMaisDeUma));
        }
        if (sistema > 0) {
            frases.add("%d cliente(s) tiveram falha de sistema (código, app ou site): verificar com o setor responsável."
                    .formatted(sistema));
        }
        return frases;
    }

    private static String fraseComparacao(long total, long anterior) {
        if (anterior == 0) {
            return "%d reclamações no mês (sem registros no mês anterior para comparar).".formatted(total);
        }
        long diferenca = total - anterior;
        if (diferenca == 0) {
            return "%d reclamações no mês, o mesmo número do mês anterior.".formatted(total);
        }
        String direcao = diferenca > 0 ? "alta" : "queda";
        return "%d reclamações no mês: %s de %s%% em relação ao mês anterior (%d)."
                .formatted(total, direcao, fmt(Math.abs(diferenca) * 100.0 / anterior), anterior);
    }

    // ================================================================== contagens

    List<Contagem> contarPorCanal(List<Reclamacao> atual, List<Reclamacao> anterior) {
        return contar(atual, anterior, r -> r.getCanal().name(), r -> r.getCanal().getDescricao(), false);
    }

    List<Contagem> contarPorGrupo(List<Reclamacao> atual, List<Reclamacao> anterior) {
        return contar(atual, anterior, r -> r.getMotivo().getGrupo().name(),
                r -> r.getMotivo().getGrupo().getDescricao(), true);
    }

    List<Contagem> contarPorMotivo(List<Reclamacao> atual, List<Reclamacao> anterior) {
        return contar(atual, anterior, r -> r.getMotivo().name(), r -> r.getMotivo().getDescricao(), true);
    }

    /**
     * Conta por uma "chave" (canal, grupo ou motivo), calcula o % sobre o total
     * e traz o número do mês anterior para comparação.
     */
    private List<Contagem> contar(List<Reclamacao> atual, List<Reclamacao> anterior,
                                  Function<Reclamacao, String> chave,
                                  Function<Reclamacao, String> descricao,
                                  boolean ordenarPorQuantidade) {
        Map<String, Long> qtdAtual = atual.stream().collect(Collectors.groupingBy(chave, Collectors.counting()));
        Map<String, Long> qtdAnterior = anterior.stream().collect(Collectors.groupingBy(chave, Collectors.counting()));

        // LinkedHashMap mantém a ordem em que as chaves aparecem
        Map<String, String> descricoes = new LinkedHashMap<>();
        atual.forEach(r -> descricoes.putIfAbsent(chave.apply(r), descricao.apply(r)));
        anterior.forEach(r -> descricoes.putIfAbsent(chave.apply(r), descricao.apply(r)));

        List<Contagem> resultado = descricoes.entrySet().stream()
                .map(e -> new Contagem(
                        e.getKey(),
                        e.getValue(),
                        qtdAtual.getOrDefault(e.getKey(), 0L),
                        percentual(qtdAtual.getOrDefault(e.getKey(), 0L), atual.size()),
                        qtdAnterior.getOrDefault(e.getKey(), 0L)))
                .toList();

        Comparator<Contagem> ordem = ordenarPorQuantidade
                ? Comparator.comparingLong(Contagem::quantidade).reversed().thenComparing(Contagem::descricao)
                : Comparator.comparing(Contagem::chave);
        return resultado.stream().sorted(ordem).toList();
    }

    /** Lojas com reclamação, da que mais reclamou para a que menos reclamou. */
    List<LojaContagem> contarPorLoja(List<Reclamacao> reclamacoes) {
        Map<String, List<Reclamacao>> porLoja = reclamacoes.stream()
                .filter(r -> r.getLoja() != null)
                .collect(Collectors.groupingBy(r -> r.getLoja().getNome()));

        return porLoja.entrySet().stream()
                .map(e -> {
                    List<Reclamacao> daLoja = e.getValue();
                    return new LojaContagem(
                            e.getKey(),
                            daLoja.stream().filter(r -> r.getCanal().isEcommerce()).count(),
                            daLoja.stream().filter(r -> r.getCanal() == Canal.PRESENCIAL).count(),
                            daLoja.stream().filter(r -> r.getCanal() == Canal.OUTROS).count(),
                            daLoja.size(),
                            contarPorMotivo(daLoja, List.of()));
                })
                .sorted(Comparator.comparingLong(LojaContagem::total).reversed().thenComparing(LojaContagem::loja))
                .toList();
    }

    /** Mesma loja + mesmo motivo repetido LIMITE_ALERTA vezes ou mais no mês. */
    List<Alerta> alertas(List<Reclamacao> reclamacoes) {
        Map<String, Map<Motivo, Long>> contagem = reclamacoes.stream()
                .filter(r -> r.getLoja() != null)
                .collect(Collectors.groupingBy(r -> r.getLoja().getNome(),
                        Collectors.groupingBy(Reclamacao::getMotivo, Collectors.counting())));

        List<Alerta> alertas = new ArrayList<>();
        contagem.forEach((loja, motivos) -> motivos.forEach((motivo, qtd) -> {
            if (qtd >= LIMITE_ALERTA) {
                alertas.add(new Alerta(loja, motivo.getDescricao(), qtd,
                        "%s teve %d reclamações de \"%s\" no mês.".formatted(loja, qtd, motivo.getDescricao())));
            }
        }));
        alertas.sort(Comparator.comparingLong(Alerta::quantidade).reversed().thenComparing(Alerta::loja));
        return alertas;
    }

    // ================================================================== auxiliares

    private List<Reclamacao> buscarDoMes(YearMonth periodo) {
        return reclamacaoRepository.findByDataAberturaGreaterThanEqualAndDataAberturaLessThanOrderByDataAberturaAsc(
                periodo.atDay(1).atStartOfDay(), periodo.plusMonths(1).atDay(1).atStartOfDay());
    }

    YearMonth periodoOuAtual(Integer ano, Integer mes) {
        if (ano == null || mes == null) {
            return YearMonth.now(clock);
        }
        return YearMonth.of(ano, mes);
    }

    private static long contarStatus(List<Reclamacao> reclamacoes, StatusReclamacao status) {
        return reclamacoes.stream().filter(r -> r.getStatus() == status).count();
    }

    private static long somarCanais(List<Contagem> porCanal, Canal... canais) {
        long soma = 0;
        for (Canal canal : canais) {
            soma += porCanal.stream().filter(c -> c.chave().equals(canal.name()))
                    .mapToLong(Contagem::quantidade).sum();
        }
        return soma;
    }

    /** "Novembro de 2026" */
    public static String nomeDoMes(YearMonth periodo) {
        String nome = periodo.getMonth().getDisplayName(TextStyle.FULL, PT_BR);
        return nome.substring(0, 1).toUpperCase(PT_BR) + nome.substring(1) + " de " + periodo.getYear();
    }

    /** "nov/26" */
    static String nomeCurto(YearMonth periodo) {
        return periodo.getMonth().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "") + "/" + (periodo.getYear() % 100);
    }

    private static double percentual(long parte, long total) {
        return total == 0 ? 0.0 : arredondar(parte * 100.0 / total);
    }

    // Uma casa decimal: 26.829... vira 26.8
    private static double arredondar(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }

    // Número no padrão brasileiro: 26,8
    static String fmt(double valor) {
        return String.format(PT_BR, "%.1f", valor);
    }
}
