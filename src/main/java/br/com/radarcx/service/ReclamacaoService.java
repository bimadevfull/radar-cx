package br.com.radarcx.service;

import br.com.radarcx.config.InicioOperacao;
import br.com.radarcx.dto.PaginaResponse;
import br.com.radarcx.dto.ReclamacaoRequest;
import br.com.radarcx.dto.ReclamacaoResponse;
import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.StatusReclamacao;
import br.com.radarcx.exception.RecursoNaoEncontradoException;
import br.com.radarcx.exception.RegraNegocioException;
import br.com.radarcx.repository.LojaRepository;
import br.com.radarcx.repository.ReclamacaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * Regras de negócio das reclamações:
 * - o cadastro precisa ser coerente (ver validarCoerencia);
 * - o status só anda para frente (ABERTO -> EM_ANDAMENTO -> RESOLVIDO);
 * - para resolver é preciso dizer o que foi feito;
 * - reclamação resolvida não pode mais ser alterada.
 */
@Service
public class ReclamacaoService {

    private final ReclamacaoRepository reclamacaoRepository;
    private final LojaRepository lojaRepository;
    private final Clock clock;
    private final InicioOperacao inicioOperacao;
    private final MesService mesService;

    // Injeção pelo construtor: dependências explícitas e fáceis de trocar por mocks nos testes
    @Autowired
    public ReclamacaoService(ReclamacaoRepository reclamacaoRepository,
                             LojaRepository lojaRepository,
                             Clock clock,
                             InicioOperacao inicioOperacao,
                             MesService mesService) {
        this.reclamacaoRepository = reclamacaoRepository;
        this.lojaRepository = lojaRepository;
        this.clock = clock;
        this.inicioOperacao = inicioOperacao;
        this.mesService = mesService;
    }

    /** Sem controle de meses (usado nos testes). */
    public ReclamacaoService(ReclamacaoRepository reclamacaoRepository, LojaRepository lojaRepository, Clock clock) {
        this(reclamacaoRepository, lojaRepository, clock, InicioOperacao.semLimite(), null);
    }

    /** Com mês de início, sem controle de meses (usado nos testes). */
    public ReclamacaoService(ReclamacaoRepository reclamacaoRepository, LojaRepository lojaRepository, Clock clock,
                             InicioOperacao inicioOperacao) {
        this(reclamacaoRepository, lojaRepository, clock, inicioOperacao, null);
    }

    @Transactional
    public ReclamacaoResponse criar(ReclamacaoRequest request) {
        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDateTime dataAbertura = request.dataAbertura() != null ? request.dataAbertura() : agora;
        if (dataAbertura.isAfter(agora)) {
            throw new RegraNegocioException("A data da reclamação não pode estar no futuro.");
        }
        validarInicioOperacao(dataAbertura);
        validarMesCriado(dataAbertura);
        Loja loja = buscarLoja(request.lojaId());
        validarCoerencia(request.canal(), request.motivo(), loja, request.numeroPedido());

        // O construtor já começa como ABERTO
        Reclamacao reclamacao = new Reclamacao(dataAbertura, request.cliente().trim(),
                request.canal(), request.motivo());
        preencherCamposOpcionais(reclamacao, request, loja);

        return ReclamacaoResponse.de(reclamacaoRepository.save(reclamacao));
    }

    @Transactional
    public ReclamacaoResponse atualizar(Long id, ReclamacaoRequest request) {
        Reclamacao reclamacao = buscarEntidade(id);
        if (reclamacao.isResolvida()) {
            throw new RegraNegocioException("Reclamação já resolvida não pode ser alterada.");
        }
        Loja loja = buscarLoja(request.lojaId());
        validarCoerencia(request.canal(), request.motivo(), loja, request.numeroPedido());

        if (request.dataAbertura() != null) {
            validarInicioOperacao(request.dataAbertura());
            validarMesCriado(request.dataAbertura());
            reclamacao.setDataAbertura(request.dataAbertura());
        }
        reclamacao.setCliente(request.cliente().trim());
        reclamacao.setCanal(request.canal());
        reclamacao.setMotivo(request.motivo());
        preencherCamposOpcionais(reclamacao, request, loja);
        // Não precisa chamar save(): dentro da transação o JPA grava as mudanças sozinho
        return ReclamacaoResponse.de(reclamacao);
    }

    @Transactional(readOnly = true)
    public ReclamacaoResponse buscarPorId(Long id) {
        return ReclamacaoResponse.de(buscarEntidade(id));
    }

    /** Lista com filtros. Se ano e mês vierem, filtra o mês; senão, busca em todo o período. */
    @Transactional(readOnly = true)
    public PaginaResponse<ReclamacaoResponse> listar(Integer ano, Integer mes, Long lojaId, Canal canal,
                                                     Motivo motivo, StatusReclamacao status, boolean pendentes,
                                                     String busca, Pageable pageable) {
        LocalDateTime inicio = LocalDateTime.of(2000, 1, 1, 0, 0);
        LocalDateTime fim = LocalDateTime.of(2100, 1, 1, 0, 0);
        if (ano != null && mes != null) {
            YearMonth periodo = YearMonth.of(ano, mes);
            inicio = periodo.atDay(1).atStartOfDay();
            fim = periodo.plusMonths(1).atDay(1).atStartOfDay();
        }
        String textoBusca = busca == null ? "" : busca.trim();

        return PaginaResponse.de(reclamacaoRepository
                .filtrar(inicio, fim, lojaId, canal, motivo, status, pendentes, textoBusca, pageable)
                .map(ReclamacaoResponse::de));
    }

    /** Todas as reclamações do mês, da mais antiga para a mais nova (planilha do relatório). */
    @Transactional(readOnly = true)
    public List<ReclamacaoResponse> listarDoMes(YearMonth periodo) {
        return reclamacaoRepository
                .findByDataAberturaGreaterThanEqualAndDataAberturaLessThanOrderByDataAberturaAsc(
                        periodo.atDay(1).atStartOfDay(), periodo.plusMonths(1).atDay(1).atStartOfDay())
                .stream().map(ReclamacaoResponse::de).toList();
    }

    /** O que ainda falta resolver (abertas e em andamento). */
    @Transactional(readOnly = true)
    public List<ReclamacaoResponse> pendentes() {
        return reclamacaoRepository.findByStatusNotOrderByDataAberturaAsc(StatusReclamacao.RESOLVIDO)
                .stream().map(ReclamacaoResponse::de).toList();
    }

    @Transactional
    public ReclamacaoResponse atualizarStatus(Long id, StatusReclamacao novoStatus, String resolucao) {
        Reclamacao reclamacao = buscarEntidade(id);

        if (reclamacao.isResolvida()) {
            throw new RegraNegocioException("Reclamação já resolvida não pode ser alterada.");
        }
        if (!reclamacao.getStatus().podeAvancarPara(novoStatus)) {
            throw new RegraNegocioException("Não é possível ir de %s para %s. O status só anda para frente."
                    .formatted(reclamacao.getStatus().getDescricao(), novoStatus.getDescricao()));
        }
        if (novoStatus == StatusReclamacao.RESOLVIDO) {
            if (resolucao == null || resolucao.isBlank()) {
                throw new RegraNegocioException("Para resolver, descreva o que foi feito (ex.: troca ou estorno na loja).");
            }
            reclamacao.setResolucao(resolucao.trim());
            reclamacao.setDataResolucao(LocalDateTime.now(clock));
        }
        reclamacao.setStatus(novoStatus);
        return ReclamacaoResponse.de(reclamacao);
    }

    @Transactional
    public void excluir(Long id) {
        reclamacaoRepository.delete(buscarEntidade(id));
    }

    /**
     * Validação do cadastro, para os relatórios saírem confiáveis:
     * - compra presencial aconteceu numa loja, então a loja é obrigatória;
     * - falha de sistema (código, app, site) só existe no canal online e não tem loja;
     * - número de pedido só faz sentido em compra online ou iFood.
     */
    void validarCoerencia(Canal canal, Motivo motivo, Loja loja, String numeroPedido) {
        if (canal == Canal.PRESENCIAL && loja == null) {
            throw new RegraNegocioException("Reclamação presencial precisa da loja.");
        }
        if (motivo.isSistema() && canal != Canal.ONLINE) {
            throw new RegraNegocioException("O motivo '" + motivo.getDescricao() + "' só existe no canal online.");
        }
        if (motivo.isSistema() && loja != null) {
            throw new RegraNegocioException("Falha de sistema não é de uma loja: deixe a loja em branco.");
        }
        if (numeroPedido != null && !numeroPedido.isBlank() && !canal.isEcommerce()) {
            throw new RegraNegocioException("Número de pedido só existe em compras online ou iFood.");
        }
    }

    /** A reclamação só entra num mês que já foi criado (botão "Criar mês"). */
    void validarMesCriado(LocalDateTime dataAbertura) {
        YearMonth mes = YearMonth.from(dataAbertura);
        if (mesService != null && !mesService.existe(mes)) {
            throw new RegraNegocioException("O mês de " + IndicadorService.nomeDoMes(mes).toLowerCase()
                    + " ainda não foi criado. Use o botão \"Criar mês\" antes de cadastrar.");
        }
    }

    /** Meses antes do início do sistema ficam nos relatórios antigos (PDF), não aqui. */
    void validarInicioOperacao(LocalDateTime dataAbertura) {
        inicioOperacao.mes().ifPresent(inicio -> {
            if (dataAbertura.isBefore(inicio.atDay(1).atStartOfDay())) {
                throw new RegraNegocioException("O Radar CX começa em " + IndicadorService.nomeDoMes(inicio).toLowerCase()
                        + ". Reclamações de meses anteriores ficam nos relatórios antigos.");
            }
        });
    }

    private void preencherCamposOpcionais(Reclamacao reclamacao, ReclamacaoRequest request, Loja loja) {
        reclamacao.setLoja(loja);
        reclamacao.setTicket(textoOuNulo(request.ticket()));
        reclamacao.setDetalhe(textoOuNulo(request.detalhe()));
        reclamacao.setNumeroPedido(textoOuNulo(request.numeroPedido()));
    }

    private Loja buscarLoja(Long lojaId) {
        if (lojaId == null) {
            return null;
        }
        return lojaRepository.findById(lojaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Loja " + lojaId + " não encontrada."));
    }

    private Reclamacao buscarEntidade(Long id) {
        return reclamacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reclamação " + id + " não encontrada."));
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
