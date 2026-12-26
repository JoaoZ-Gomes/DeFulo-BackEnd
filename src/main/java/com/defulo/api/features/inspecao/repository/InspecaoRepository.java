package com.defulo.api.features.inspecao.repository;

import com.defulo.api.features.inspecao.model.InspecaoCampo;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface InspecaoRepository extends JpaRepository<InspecaoCampo, Long> {

    /** O localId é gerado no aparelho e identifica o laudo em reenvios. */
    Optional<InspecaoCampo> findByLocalId(String localId);

    /** Faz os laudos do engenheiro voltarem no próximo pull. */
    @Modifying
    @Query("update InspecaoCampo i set i.atualizadoEm = :agora where i.engenheiro.id = :engenheiroId")
    void marcarAtualizadas(Long engenheiroId, LocalDateTime agora);

    long countByTalhaoId(Long talhaoId);

    long countByEngenheiroId(Long engenheiroId);

    @EntityGraph(attributePaths = "engenheiro")
    Page<InspecaoCampo> findByTalhaoId(Long talhaoId, Pageable pageable);

    List<InspecaoCampo> findByAtualizadoEmGreaterThanEqual(LocalDateTime desde);

    List<InspecaoCampo> findByFazendaProdutorIdAndAtualizadoEmGreaterThanEqual(Long produtorId, LocalDateTime desde);

    List<InspecaoCampo> findByTalhaoIdAndAtualizadoEmGreaterThanEqual(Long talhaoId, LocalDateTime desde);
}
