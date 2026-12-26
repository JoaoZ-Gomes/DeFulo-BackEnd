package com.defulo.api.features.safra.repository;

import com.defulo.api.features.safra.model.Safra;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SafraRepository extends JpaRepository<Safra, Long> {

    Optional<Safra> findByTalhaoIdAndEncerradaEmIsNull(Long talhaoId);

    boolean existsByTalhaoId(Long talhaoId);

    List<Safra> findByDataAtualizacaoGreaterThanEqual(LocalDateTime desde);

    List<Safra> findByTalhaoFazendaProdutorIdAndDataAtualizacaoGreaterThanEqual(Long produtorId, LocalDateTime desde);

    List<Safra> findByTalhaoIdAndDataAtualizacaoGreaterThanEqual(Long talhaoId, LocalDateTime desde);
}
