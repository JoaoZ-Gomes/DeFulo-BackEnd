package com.defulo.api.features.inspecao.repository;

import com.defulo.api.features.inspecao.model.InspecaoCampo;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InspecaoRepository extends JpaRepository<InspecaoCampo, Long> {

    /** O localId é gerado no aparelho e identifica o laudo em reenvios. */
    Optional<InspecaoCampo> findByLocalId(String localId);

    long countByTalhaoId(Long talhaoId);

    long countByEngenheiroId(Long engenheiroId);

    @EntityGraph(attributePaths = "engenheiro")
    Page<InspecaoCampo> findByTalhaoId(Long talhaoId, Pageable pageable);

    List<InspecaoCampo> findByAtualizadoEmGreaterThanEqual(LocalDateTime desde);

    List<InspecaoCampo> findByFazendaProdutorIdAndAtualizadoEmGreaterThanEqual(Long produtorId, LocalDateTime desde);

    List<InspecaoCampo> findByTalhaoIdAndAtualizadoEmGreaterThanEqual(Long talhaoId, LocalDateTime desde);
}
