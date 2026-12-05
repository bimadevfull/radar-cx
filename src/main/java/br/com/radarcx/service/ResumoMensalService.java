package br.com.radarcx.service;

import br.com.radarcx.dto.ResumoMensalRequest;
import br.com.radarcx.dto.ResumoMensalResponse;
import br.com.radarcx.entity.ResumoMensal;
import br.com.radarcx.repository.ResumoMensalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;

/** Fechamento do mês: volume do chatbot, dias úteis, destaques e ações escritos pelo CX. */
@Service
public class ResumoMensalService {

    private final ResumoMensalRepository repository;

    public ResumoMensalService(ResumoMensalRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public ResumoMensalResponse buscar(int ano, int mes) {
        YearMonth.of(ano, mes); // valida o mês (13 lança DateTimeException -> 400)
        return repository.findByAnoAndMes(ano, mes)
                .map(ResumoMensalResponse::de)
                .orElse(ResumoMensalResponse.vazio(ano, mes));
    }

    /** Cria se ainda não existe, atualiza se já existe ("upsert"). */
    @Transactional
    public ResumoMensalResponse salvar(int ano, int mes, ResumoMensalRequest request) {
        YearMonth.of(ano, mes);
        ResumoMensal resumo = repository.findByAnoAndMes(ano, mes)
                .orElseGet(() -> new ResumoMensal(ano, mes));
        resumo.setTotalAtendimentos(request.totalAtendimentos());
        resumo.setDiasUteis(request.diasUteis());
        resumo.setDestaques(request.destaques());
        resumo.setAcoesSugeridas(request.acoesSugeridas());
        resumo.setObservacoes(request.observacoes());
        return ResumoMensalResponse.de(repository.save(resumo));
    }
}
