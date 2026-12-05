package br.com.radarcx.repository;

import br.com.radarcx.entity.Loja;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// O Spring Data cria a implementação sozinho a partir do nome dos métodos
public interface LojaRepository extends JpaRepository<Loja, Long> {

    List<Loja> findAllByOrderByNomeAsc();

    Optional<Loja> findByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);
}
