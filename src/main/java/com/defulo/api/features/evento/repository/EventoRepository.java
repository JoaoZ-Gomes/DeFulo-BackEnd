package com.defulo.api.features.evento.repository;

import com.defulo.api.features.evento.model.EventoManejo;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EventoRepository extends JpaRepository<EventoManejo, Long> {


    /** Lista paginada de eventos de um talhão, ordenada por data desc. */
    @EntityGraph(attributePaths = {"talhao", "rtv"})
    Page<EventoManejo> findByTalhaoId(Long talhaoId, Pageable pageable);

    /** Lista eventos modificados após um determinado momento (para pull sync incremental). */
    List<EventoManejo> findByDataAtualizacaoGreaterThanEqual(LocalDateTime desde);

    List<EventoManejo> findByTalhaoFazendaProdutorIdAndDataAtualizacaoGreaterThanEqual(
            Long produtorId, LocalDateTime desde);

    List<EventoManejo> findByTalhaoIdAndDataAtualizacaoGreaterThanEqual(Long talhaoId, LocalDateTime desde);

    /** Conta quantos eventos de manejo um talhão possui — usado para bloquear exclusão com dependentes. */
    long countByTalhaoId(Long talhaoId);
}
