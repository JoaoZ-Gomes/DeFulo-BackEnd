package com.defulo.api.infrastructure.sync.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Registro excluído no servidor, guardado para o pull avisar os outros aparelhos. */
@Entity
@Table(name = "sync_exclusoes")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class SyncExclusao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "remote_id", nullable = false)
    private Long remoteId;

    @Column(name = "produtor_id")
    private Long produtorId;

    @Column(name = "talhao_id")
    private Long talhaoId;

    @Column(name = "excluido_em", nullable = false)
    private LocalDateTime excluidoEm;
}
