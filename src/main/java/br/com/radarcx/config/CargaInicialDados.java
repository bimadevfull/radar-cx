package br.com.radarcx.config;

import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.GrupoMotivo;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.ResumoMensal;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.repository.LojaRepository;
import br.com.radarcx.repository.ReclamacaoRepository;
import br.com.radarcx.repository.ResumoMensalRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Popula o banco com dados FICTÍCIOS na primeira vez que a aplicação sobe,
 * para as telas e os relatórios já abrirem com informação.
 *
 * O primeiro mês do sistema (novembro de 2026) recebe reclamações fictícias, como mês de TESTE.
 * Os meses seguintes até hoje (dezembro) são criados ZERADOS, para o uso real. O Random usa semente fixa:
 * os números saem sempre iguais, o que ajuda a apresentar o projeto.
 *
 * Só roda com radarcx.dados-exemplo=true (modo demonstração).
 * Na versão .exe fica desligado: o sistema começa zerado para uso real.
 */
@Component
@ConditionalOnProperty(name = "radarcx.dados-exemplo", havingValue = "true")
@Order(1)
public class CargaInicialDados implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicialDados.class);

    private static final String[] NOMES = {
            "Ana", "Bruno", "Camila", "Diego", "Eduarda", "Felipe", "Gabriela", "Henrique", "Isabela", "João",
            "Karina", "Leonardo", "Mariana", "Nicolas", "Olívia", "Paulo", "Queila", "Rafael", "Sabrina", "Tiago",
            "Úrsula", "Vinícius", "Wesley", "Yasmin", "Zélia", "Renata", "Marcos", "Luana", "Sérgio", "Patrícia"
    };

    // Produtos e situações inventados, só para dar cara de verdade aos dados de exemplo
    private static final Map<Motivo, String[]> DETALHES = Map.ofEntries(
            Map.entry(Motivo.PRODUTO_FALTANDO, new String[]{"Arroz 5 kg", "Detergente", "Pacote de café",
                    "Leite em pó", "Achocolatado", "Azeite", "Shampoo", "Item não informado"}),
            Map.entry(Motivo.PRODUTO_TROCADO, new String[]{"Veio feijão preto no lugar do carioca",
                    "Veio suco néctar no lugar do integral"}),
            Map.entry(Motivo.ATRASO_ENTREGA, new String[]{"Entrega fora do horário combinado",
                    "Pedido chegou no dia seguinte"}),
            Map.entry(Motivo.MOTORISTA_ENTREGADOR, new String[]{"Compras deixadas na portaria sem aviso",
                    "Entregador sem identificação"}),
            Map.entry(Motivo.QUALIDADE_RUIM, new String[]{"Presunto", "Tomate", "Pão de forma mofado",
                    "Linguiça", "Mamão", "Requeijão"}),
            Map.entry(Motivo.MARCA_PROPRIA, new String[]{"Café marca própria", "Papel toalha marca própria",
                    "Extrato de tomate marca própria"}),
            Map.entry(Motivo.FABRICACAO_PROPRIA, new String[]{"Torta da confeitaria", "Pão de queijo"}),
            Map.entry(Motivo.REFRIGERACAO_INEFICAZ, new String[]{"Laticínios fora da temperatura",
                    "Balcão de frios desligado"}),
            Map.entry(Motivo.FUNCIONARIO_LOJA, new String[]{"Atendimento no balcão de frios", "Postura no caixa"}),
            Map.entry(Motivo.FUNCIONAMENTO_LOJA, new String[]{"Fila no hortifrúti", "Carrinhos insuficientes",
                    "Estacionamento lotado"}),
            Map.entry(Motivo.CONTATO_TELEFONICO, new String[]{"Telefone da loja sempre ocupado"}),
            Map.entry(Motivo.COBRANCA_ESTORNO, new String[]{"Preço da gôndola diferente do caixa",
                    "Cobrança repetida no cartão", "Troco errado"}),
            Map.entry(Motivo.NAO_RECEBE_CODIGO, new String[]{"Código de verificação não chegou",
                    "E-mail de confirmação não chegou"}),
            Map.entry(Motivo.APP_SITE_INSTAVEL, new String[]{"Site fora do ar no pagamento"}),
            Map.entry(Motivo.OUTROS, new String[]{"Sugestão de produto", "Dúvida sobre cadastro"})
    );

    private static final Map<Motivo, String> RESOLUCOES = Map.ofEntries(
            Map.entry(Motivo.PRODUTO_FALTANDO, "Estorno do item faltante e aviso à separação da loja."),
            Map.entry(Motivo.PRODUTO_TROCADO, "Loja fez a troca pelo item correto."),
            Map.entry(Motivo.ATRASO_ENTREGA, "Status conferido com a loja e nova previsão informada ao cliente."),
            Map.entry(Motivo.MOTORISTA_ENTREGADOR, "Ocorrência encaminhada à logística; cliente recebeu retorno."),
            Map.entry(Motivo.QUALIDADE_RUIM, "Cliente orientado a voltar à loja com o produto e a nota fiscal; troca realizada."),
            Map.entry(Motivo.MARCA_PROPRIA, "Cliente orientado a voltar à loja com o produto e a nota fiscal; estorno realizado. Fornecedor avisado."),
            Map.entry(Motivo.FABRICACAO_PROPRIA, "Cliente orientado a voltar à loja com o produto e a nota fiscal; troca realizada."),
            Map.entry(Motivo.REFRIGERACAO_INEFICAZ, "Manutenção acionada; cliente recebeu retorno."),
            Map.entry(Motivo.FUNCIONARIO_LOJA, "Relato apurado com a gerência da loja; cliente recebeu retorno."),
            Map.entry(Motivo.FUNCIONAMENTO_LOJA, "Relato encaminhado à gerência; cliente recebeu retorno."),
            Map.entry(Motivo.CONTATO_TELEFONICO, "Dúvida resolvida pelo SAC."),
            Map.entry(Motivo.COBRANCA_ESTORNO, "Valor conferido com o cupom fiscal e estorno da diferença."),
            Map.entry(Motivo.NAO_RECEBE_CODIGO, "Código reenviado; setor responsável avisado sobre o disparo."),
            Map.entry(Motivo.APP_SITE_INSTAVEL, "Setor responsável corrigiu a falha; cliente orientado."),
            Map.entry(Motivo.OUTROS, "Cliente orientado.")
    );

    private final LojaRepository lojaRepository;
    private final ReclamacaoRepository reclamacaoRepository;
    private final ResumoMensalRepository resumoMensalRepository;
    private final Clock clock;
    private final InicioOperacao inicioOperacao;
    private final Random random = new Random(2026);

    private int proximoTicket = 50_001;
    private int proximoPedido = 2_100_001;

    public CargaInicialDados(LojaRepository lojaRepository,
                             ReclamacaoRepository reclamacaoRepository,
                             ResumoMensalRepository resumoMensalRepository,
                             Clock clock,
                             InicioOperacao inicioOperacao) {
        this.inicioOperacao = inicioOperacao;
        this.lojaRepository = lojaRepository;
        this.reclamacaoRepository = reclamacaoRepository;
        this.resumoMensalRepository = resumoMensalRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (lojaRepository.count() > 0) {
            return; // já tem dados: não faz nada (importante no PostgreSQL, que guarda entre execuções)
        }

        List<Loja> lojas = lojaRepository.saveAll(List.of(
                new Loja("Jardim Primavera", "Campinas"),
                new Loja("Vila Aurora", "Campinas"),
                new Loja("Parque das Águas", "Sorocaba"),
                new Loja("Bela Vista", "Sorocaba"),
                new Loja("Monte Claro", "Jundiaí"),
                new Loja("Lago Azul", "Jundiaí"),
                new Loja("Alto da Colina", "Ribeirão Preto"),
                new Loja("Recanto Verde", "Ribeirão Preto"),
                new Loja("Horizonte", "São José dos Campos"),
                new Loja("Solar das Palmeiras", "São José dos Campos")
        ));

        LocalDateTime agora = LocalDateTime.now(clock);
        YearMonth atual = YearMonth.from(agora);
        int total = 0;
        // Mês de teste = primeiro mês do sistema (novembro de 2026), completo e já fechado
        YearMonth mesTeste = inicioOperacao.mes().orElse(atual.minusMonths(1));
        total += gerarMes(mesTeste, lojas, 40 + random.nextInt(10), agora);
        salvarResumo(mesTeste, true);

        // Do mês seguinte até hoje: meses criados, mas ZERADOS (uso real)
        for (YearMonth mes = mesTeste.plusMonths(1); !mes.isAfter(atual); mes = mes.plusMonths(1)) {
            resumoMensalRepository.save(new ResumoMensal(mes.getYear(), mes.getMonthValue()));
        }

        log.info("Dados de teste carregados em {}: {} lojas e {} reclamações. Meses seguintes começam zerados.",
                mesTeste, lojas.size(), total);
    }

    private int gerarMes(YearMonth mes, List<Loja> lojas, int quantidade, LocalDateTime agora) {
        List<Reclamacao> lista = new ArrayList<>();
        int ultimoDia = mes.equals(YearMonth.from(agora)) ? agora.getDayOfMonth() : mes.lengthOfMonth();
        for (int i = 0; i < quantidade; i++) {
            LocalDateTime data = mes.atDay(1 + random.nextInt(ultimoDia)).atTime(8 + random.nextInt(12), random.nextInt(60));
            if (data.isAfter(agora)) {
                data = agora.minusHours(1 + random.nextInt(6));
            }
            Reclamacao r = novaReclamacao(data, lojas);
            definirAndamento(r, agora);
            lista.add(r);
        }
        reclamacaoRepository.saveAll(lista);
        return lista.size();
    }

    private Reclamacao novaReclamacao(LocalDateTime data, List<Loja> lojas) {
        Canal canal = sortearCanal();
        Motivo motivo = sortearMotivo(canal);
        String cliente = NOMES[random.nextInt(NOMES.length)];

        Reclamacao r = new Reclamacao(data, cliente, canal, motivo);
        r.setTicket(String.valueOf(proximoTicket++));
        String[] detalhes = DETALHES.get(motivo);
        r.setDetalhe(detalhes[random.nextInt(detalhes.length)]);

        // Falha de sistema e "outros" não têm loja; o resto tem
        if (!motivo.isSistema() && canal != Canal.OUTROS) {
            r.setLoja(sortearLoja(canal, motivo, lojas));
        }
        if (canal.isEcommerce() && !motivo.isSistema() && random.nextInt(10) < 8) {
            r.setNumeroPedido(String.valueOf(proximoPedido++));
        }
        return r;
    }

    /**
     * O SAC resolve quase tudo na hora. O que precisa ser apurado
     * (pedido online, funcionário, funcionamento da loja) pode levar alguns dias.
     */
    private void definirAndamento(Reclamacao r, LocalDateTime agora) {
        boolean precisaApurar = r.getCanal().isEcommerce()
                || r.getMotivo().getGrupo() == GrupoMotivo.ATENDIMENTO_LOJA;
        LocalDateTime resolucao = precisaApurar && random.nextInt(10) < 4
                ? r.getDataAbertura().plusDays(1 + random.nextInt(3))
                : r.getDataAbertura().plusMinutes(20 + random.nextInt(120));

        if (resolucao.isAfter(agora)) {
            // Ainda não deu tempo: fica aberta ou em andamento
            r.setStatus(precisaApurar ? StatusReclamacao.EM_ANDAMENTO : StatusReclamacao.ABERTO);
            return;
        }
        r.setStatus(StatusReclamacao.RESOLVIDO);
        r.setResolucao(RESOLUCOES.get(r.getMotivo()));
        r.setDataResolucao(resolucao);
    }

    private Canal sortearCanal() {
        int n = random.nextInt(100);
        if (n < 49) {
            return Canal.ONLINE;
        }
        if (n < 94) {
            return Canal.PRESENCIAL;
        }
        if (n < 97) {
            return Canal.OUTROS;
        }
        return Canal.IFOOD;
    }

    private Motivo sortearMotivo(Canal canal) {
        int n = random.nextInt(100);
        return switch (canal) {
            case ONLINE -> n < 52 ? Motivo.PRODUTO_FALTANDO
                    : n < 65 ? Motivo.ATRASO_ENTREGA
                    : n < 77 ? Motivo.MOTORISTA_ENTREGADOR
                    : n < 87 ? Motivo.NAO_RECEBE_CODIGO
                    : n < 94 ? Motivo.QUALIDADE_RUIM
                    : Motivo.PRODUTO_TROCADO;
            case PRESENCIAL -> n < 32 ? Motivo.QUALIDADE_RUIM
                    : n < 46 ? Motivo.MARCA_PROPRIA
                    : n < 60 ? Motivo.COBRANCA_ESTORNO
                    : n < 72 ? Motivo.FUNCIONARIO_LOJA
                    : n < 80 ? Motivo.FUNCIONAMENTO_LOJA
                    : n < 87 ? Motivo.FABRICACAO_PROPRIA
                    : n < 94 ? Motivo.REFRIGERACAO_INEFICAZ
                    : Motivo.CONTATO_TELEFONICO;
            case IFOOD -> n < 50 ? Motivo.ATRASO_ENTREGA : Motivo.PRODUTO_FALTANDO;
            case OUTROS -> n < 50 ? Motivo.MOTORISTA_ENTREGADOR : n < 80 ? Motivo.MARCA_PROPRIA : Motivo.OUTROS;
        };
    }

    /** A loja Jardim Primavera concentra "produto faltando": assim o painel mostra um alerta de repetição. */
    private Loja sortearLoja(Canal canal, Motivo motivo, List<Loja> lojas) {
        if (canal == Canal.ONLINE && motivo == Motivo.PRODUTO_FALTANDO && random.nextInt(100) < 40) {
            return lojas.getFirst();
        }
        // As primeiras lojas da lista são maiores e recebem mais reclamações
        int indice = Math.min(random.nextInt(lojas.size()), random.nextInt(lojas.size()));
        return lojas.get(indice);
    }

    private void salvarResumo(YearMonth mes, boolean ultimoMesFechado) {
        ResumoMensal resumo = new ResumoMensal(mes.getYear(), mes.getMonthValue());
        resumo.setTotalAtendimentos(780 + random.nextInt(260));
        resumo.setDiasUteis(contarDiasUteis(mes));
        if (ultimoMesFechado) {
            resumo.setAcoesSugeridas("""
                    1. Reforçar a conferência dos pedidos online na loja Jardim Primavera.
                    2. Revisar a exposição e a validade dos perecíveis nas lojas com mais casos de qualidade.
                    3. Alinhar com a equipe de entregas o padrão de atendimento ao cliente.""");
        }
        resumoMensalRepository.save(resumo);
    }

    // Segunda a sexta (não considera feriados: o CX pode ajustar na tela de relatório)
    private static int contarDiasUteis(YearMonth mes) {
        int dias = 0;
        for (LocalDate d = mes.atDay(1); !d.isAfter(mes.atEndOfMonth()); d = d.plusDays(1)) {
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                dias++;
            }
        }
        return dias;
    }
}
