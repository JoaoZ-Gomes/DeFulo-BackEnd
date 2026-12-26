package com.defulo.api.features.safra.model;

import com.defulo.api.features.talhao.model.Talhao;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Ciclo de uma cultura no talhão, do preparo à colheita. Há no máximo uma aberta por talhão. */
@Entity
@Table(name = "safras")
@Getter
@Setter
@NoArgsConstructor
public class Safra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "talhao_id", nullable = false)
    private Talhao talhao;

    @Column(nullable = false, length = 50)
    private String cultura;

    @Column(length = 100)
    private String cultivar;

    @Column(name = "data_plantio", nullable = false)
    private LocalDate dataPlantio;

    /** Área plantada nesta safra; a do talhão pode mudar depois. */
    @Column(name = "area_ha", nullable = false)
    private Double areaHa;

    /** Nula enquanto a safra está aberta. */
    @Column(name = "encerrada_em")
    private LocalDate encerradaEm;

    /** Total colhido, informado ao encerrar. */
    @Column(name = "producao_kg")
    private Double producaoKg;

    @Column(name = "data_criacao", nullable = false, updatable = false)
    private LocalDateTime dataCriacao;

    @Column(name = "data_atualizacao", nullable = false)
    private LocalDateTime dataAtualizacao;

    @PrePersist
    protected void onCreate() {
        this.dataCriacao = LocalDateTime.now();
        this.dataAtualizacao = this.dataCriacao;
    }

    @PreUpdate
    protected void onUpdate() {
        this.dataAtualizacao = LocalDateTime.now();
    }
}
