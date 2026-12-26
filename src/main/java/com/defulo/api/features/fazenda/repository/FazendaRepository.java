package com.defulo.api.features.fazenda.repository;

import com.defulo.api.features.fazenda.model.Fazenda;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FazendaRepository extends JpaRepository<Fazenda, Long> {

    /** Lista todas as fazendas de um produtor específico. */
    @EntityGraph(attributePaths = "produtor")
    List<Fazenda> findByProdutorId(Long produtorId);

    /** Paginação das fazendas de um produtor. */
    @EntityGraph(attributePaths = "produtor")
    Page<Fazenda> findByProdutorId(Long produtorId, Pageable pageable);

    /** Verifica se o produtor já tem uma fazenda com o mesmo nome. */
    boolean existsByNomeAndProdutorId(String nome, Long produtorId);

    /** Conta quantas fazendas um produtor possui — usado para bloquear exclusão com dependentes. */
    long countByProdutorId(Long produtorId);

    /** Lista fazendas modificadas após um determinado momento (para pull sync incremental). */
    @Override
    @EntityGraph(attributePaths = "produtor")
    Page<Fazenda> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "produtor")
    List<Fazenda> findByDataAtualizacaoGreaterThanEqual(LocalDateTime desde);

    @EntityGraph(attributePaths = "produtor")
    List<Fazenda> findByProdutorIdAndDataAtualizacaoGreaterThanEqual(Long produtorId, LocalDateTime desde);
}
