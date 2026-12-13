package br.com.radarcx.repository;

import br.com.radarcx.entity.Canal;
import br.com.radarcx.entity.Motivo;
import br.com.radarcx.entity.Reclamacao;
import br.com.radarcx.entity.StatusReclamacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReclamacaoRepository extends JpaRepository<Reclamacao, Long> {

    /**
     * Listagem com filtros opcionais.
     * Quando um filtro vem null, "(:param IS NULL OR ...)" fica verdadeiro e o filtro é ignorado.
     * A busca por texto usa '' (vazio) para "sem busca".
     * pendentes = true traz só o que ainda não foi resolvido.
     */
    @Query("""
            SELECT r FROM Reclamacao r LEFT JOIN r.loja l
            WHERE r.dataAbertura >= :inicio AND r.dataAbertura < :fim
              AND (:lojaId IS NULL OR l.id = :lojaId)
              AND (:canal IS NULL OR r.canal = :canal)
              AND (:motivo IS NULL OR r.motivo = :motivo)
              AND (:status IS NULL OR r.status = :status)
              AND (:pendentes = false OR r.status <> br.com.radarcx.entity.StatusReclamacao.RESOLVIDO)
              AND (:busca = ''
                   OR LOWER(r.cliente) LIKE LOWER(CONCAT('%', :busca, '%'))
                   OR r.ticket = :busca
                   OR r.numeroPedido = :busca)
            """)
    Page<Reclamacao> filtrar(@Param("inicio") LocalDateTime inicio,
                             @Param("fim") LocalDateTime fim,
                             @Param("lojaId") Long lojaId,
                             @Param("canal") Canal canal,
                             @Param("motivo") Motivo motivo,
                             @Param("status") StatusReclamacao status,
                             @Param("pendentes") boolean pendentes,
                             @Param("busca") String busca,
                             Pageable pageable);

    // Todas as reclamações de um período (usado nos indicadores e no relatório)
    List<Reclamacao> findByDataAberturaGreaterThanEqualAndDataAberturaLessThanOrderByDataAberturaAsc(
            LocalDateTime inicio, LocalDateTime fim);

    // Tudo que ainda não foi resolvido, da mais antiga para a mais nova
    List<Reclamacao> findByStatusNotOrderByDataAberturaAsc(StatusReclamacao status);

    // Data da reclamação mais antiga (null se ainda não tem nenhuma)
    @Query("SELECT MIN(r.dataAbertura) FROM Reclamacao r")
    LocalDateTime buscarPrimeiraData();

    boolean existsByLojaId(Long lojaId);

    boolean existsByTicket(String ticket);
}
