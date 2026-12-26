package com.defulo.api.features.talhao.repository;

import com.defulo.api.features.talhao.model.Talhao;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TalhaoRepository extends JpaRepository<Talhao, Long> {

    /** Lista todos os talhões de uma fazenda. */
    @EntityGraph(attributePaths = "fazenda")
    List<Talhao> findByFazendaId(Long fazendaId);

    /** Lista paginada de talhões por fazenda. */
    @EntityGraph(attributePaths = "fazenda")
    Page<Talhao> findByFazendaId(Long fazendaId, Pageable pageable);

    /** Verifica unicidade de número dentro da mesma fazenda. */
    boolean existsByNumeroAndFazendaId(String numero, Long fazendaId);

    /** Conta quantos talhões uma fazenda possui — usado para bloquear exclusão com dependentes. */
    long countByFazendaId(Long fazendaId);

    /** Lista talhões modificados após um determinado momento (para pull sync incremental). */
    @EntityGraph(attributePaths = "fazenda")
    List<Talhao> findByDataAtualizacaoGreaterThanEqual(LocalDateTime desde);

    @EntityGraph(attributePaths = "fazenda")
    List<Talhao> findByFazendaProdutorIdAndDataAtualizacaoGreaterThanEqual(Long produtorId, LocalDateTime desde);

    @EntityGraph(attributePaths = "fazenda")
    List<Talhao> findByIdAndDataAtualizacaoGreaterThanEqual(Long id, LocalDateTime desde);
}
