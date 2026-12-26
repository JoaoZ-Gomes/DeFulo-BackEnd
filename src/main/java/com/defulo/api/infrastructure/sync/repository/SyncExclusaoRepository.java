package com.defulo.api.infrastructure.sync.repository;

import com.defulo.api.infrastructure.sync.model.SyncExclusao;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SyncExclusaoRepository extends JpaRepository<SyncExclusao, Long> {

    List<SyncExclusao> findByExcluidoEmGreaterThanEqual(LocalDateTime desde);

    List<SyncExclusao> findByProdutorIdAndExcluidoEmGreaterThanEqual(Long produtorId, LocalDateTime desde);

    List<SyncExclusao> findByTalhaoIdAndExcluidoEmGreaterThanEqual(Long talhaoId, LocalDateTime desde);
}
