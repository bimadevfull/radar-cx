package br.com.radarcx.service;

import br.com.radarcx.dto.LojaRequest;
import br.com.radarcx.dto.LojaResponse;
import br.com.radarcx.entity.Loja;
import br.com.radarcx.exception.RecursoNaoEncontradoException;
import br.com.radarcx.exception.RegraNegocioException;
import br.com.radarcx.repository.LojaRepository;
import br.com.radarcx.repository.ReclamacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LojaService {

    private final LojaRepository lojaRepository;
    private final ReclamacaoRepository reclamacaoRepository;

    // Injeção pelo construtor: dependências explícitas e fáceis de trocar por mocks nos testes
    public LojaService(LojaRepository lojaRepository, ReclamacaoRepository reclamacaoRepository) {
        this.lojaRepository = lojaRepository;
        this.reclamacaoRepository = reclamacaoRepository;
    }

    @Transactional(readOnly = true)
    public List<LojaResponse> listar() {
        return lojaRepository.findAllByOrderByNomeAsc().stream().map(LojaResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public LojaResponse buscarPorId(Long id) {
        return LojaResponse.de(buscarEntidade(id));
    }

    @Transactional
    public LojaResponse criar(LojaRequest request) {
        String nome = request.nome().trim();
        if (lojaRepository.existsByNomeIgnoreCase(nome)) {
            throw new RegraNegocioException("Já existe uma loja com o nome '" + nome + "'.");
        }
        Loja loja = lojaRepository.save(new Loja(nome, request.cidade().trim()));
        return LojaResponse.de(loja);
    }

    @Transactional
    public LojaResponse atualizar(Long id, LojaRequest request) {
        Loja loja = buscarEntidade(id);
        String nome = request.nome().trim();
        if (lojaRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new RegraNegocioException("Já existe outra loja com o nome '" + nome + "'.");
        }
        loja.setNome(nome);
        loja.setCidade(request.cidade().trim());
        // Não precisa chamar save(): dentro da transação o JPA grava as mudanças sozinho
        return LojaResponse.de(loja);
    }

    @Transactional
    public void excluir(Long id) {
        Loja loja = buscarEntidade(id);
        if (reclamacaoRepository.existsByLojaId(id)) {
            throw new RegraNegocioException(
                    "A loja '" + loja.getNome() + "' tem reclamações registradas e não pode ser excluída.");
        }
        lojaRepository.delete(loja);
    }

    Loja buscarEntidade(Long id) {
        return lojaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Loja " + id + " não encontrada."));
    }
}
