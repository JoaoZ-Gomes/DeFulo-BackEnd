package com.defulo.api.features.auth.repository;

import com.defulo.api.features.auth.model.Sessao;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessaoRepository extends JpaRepository<Sessao, Long> {

    @EntityGraph(attributePaths = "usuario")
    Optional<Sessao> findByTokenHash(String tokenHash);

    void deleteByTokenHash(String tokenHash);

    void deleteByUsuarioIdAndTokenHashNot(Long usuarioId, String tokenHash);

    void deleteByUsuarioIdAndExpiraEmBefore(Long usuarioId, LocalDateTime data);
}
