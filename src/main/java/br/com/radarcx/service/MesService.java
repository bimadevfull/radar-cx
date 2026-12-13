package br.com.radarcx.service;

import br.com.radarcx.config.InicioOperacao;
import br.com.radarcx.entity.ResumoMensal;
import br.com.radarcx.exception.RegraNegocioException;
import br.com.radarcx.repository.ResumoMensalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.YearMonth;
import java.util.List;

/**
 * Controla os meses de trabalho do sistema.
 *
 * O sistema nasce com um mês só (o mês de início, ex.: dezembro de 2026).
 * Quando o mês termina, o CX clica em "Criar mês" e o próximo mês passa a existir.
 * Só é possível cadastrar reclamação num mês que já foi criado.
 *
 * Cada mês é guardado como um ResumoMensal (o "fechamento" do mês),
 * que depois recebe o total de atendimentos, os destaques e as ações.
 */
@Service
public class MesService {

    private final ResumoMensalRepository repository;
    private final InicioOperacao inicioOperacao;
    private final Clock clock;

    public MesService(ResumoMensalRepository repository, InicioOperacao inicioOperacao, Clock clock) {
        this.repository = repository;
        this.inicioOperacao = inicioOperacao;
        this.clock = clock;
    }

    /** Meses criados, do mais novo para o mais antigo. */
    @Transactional(readOnly = true)
    public List<YearMonth> listar() {
        return repository.findAllByOrderByAnoDescMesDesc().stream()
                .map(r -> YearMonth.of(r.getAno(), r.getMes()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean existe(YearMonth mes) {
        return repository.existsByAnoAndMes(mes.getYear(), mes.getMonthValue());
    }

    /**
     * Cria o mês seguinte ao último mês criado.
     * Não deixa criar meses muito à frente: no máximo o mês que vem.
     */
    @Transactional
    public YearMonth criarProximo() {
        List<YearMonth> meses = listar();
        YearMonth proximo = meses.isEmpty() ? mesInicial() : meses.getFirst().plusMonths(1);
        YearMonth limite = YearMonth.now(clock).plusMonths(1);
        if (proximo.isAfter(limite)) {
            throw new RegraNegocioException("Ainda não dá para criar " + IndicadorService.nomeDoMes(proximo).toLowerCase()
                    + ". O próximo mês pode ser criado quando o mês atual estiver terminando.");
        }
        repository.save(new ResumoMensal(proximo.getYear(), proximo.getMonthValue()));
        return proximo;
    }

    /** Na primeira vez que o sistema liga, cria o mês de início. */
    @Transactional
    public void garantirMesInicial() {
        if (repository.count() == 0) {
            YearMonth inicial = mesInicial();
            repository.save(new ResumoMensal(inicial.getYear(), inicial.getMonthValue()));
        }
    }

    private YearMonth mesInicial() {
        return inicioOperacao.mes().orElse(YearMonth.now(clock));
    }
}
