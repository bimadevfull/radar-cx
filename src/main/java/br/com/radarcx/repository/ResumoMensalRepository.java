package br.com.radarcx.repository;

import br.com.radarcx.entity.ResumoMensal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumoMensalRepository extends JpaRepository<ResumoMensal, Long> {

    Optional<ResumoMensal> findByAnoAndMes(int ano, int mes);

    boolean existsByAnoAndMes(int ano, int mes);

    List<ResumoMensal> findAllByOrderByAnoDescMesDesc();
}
