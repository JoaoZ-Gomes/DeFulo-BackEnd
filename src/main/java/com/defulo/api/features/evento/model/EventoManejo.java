package com.defulo.api.features.evento.model;

import com.defulo.api.features.rtv.model.Rtv;
import com.defulo.api.features.safra.model.Safra;
import com.defulo.api.features.talhao.model.Talhao;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "eventos_manejo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoManejo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime data;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoEvento tipo;

    @Column(nullable = false, length = 100)
    private String nome;

    private String descricao;

    /** Valor numérico da quantidade aplicada (ex: 50.5). */
    @Column(name = "quantidade_valor")
    private Double quantidadeValor;

    /** Unidade de medida da quantidade (ex: "kg", "L", "m³"). */
    @Column(name = "quantidade_unidade", length = 20)
    private String quantidadeUnidade;

    /** Quantidade como a pessoa escreveu no app (ex: "20mm", "2 sacos/ha"). */
    @Column(name = "quantidade_informada", length = 100)
    private String quantidadeInformada;

    /** Quem executou a atividade; pode não ser usuário do sistema. */
    @Column(length = 100)
    private String responsavel;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private StatusEvento status;

    /** Só em eventos do tipo APLICACAO. */
    @Convert(converter = AplicacaoConverter.class)
    private Aplicacao aplicacao;

    /** Gasto total do evento, em reais. */
    private BigDecimal custo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "talhao_id")
    private Talhao talhao;

    /** Nula no que foi registrado sem safra aberta. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "safra_id")
    private Safra safra;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rtv_id")
    private Rtv rtv;

    @Column(name = "data_atualizacao")
    private LocalDateTime dataAtualizacao;

    @PrePersist
    protected void onCreate() {
        this.dataAtualizacao = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.dataAtualizacao = LocalDateTime.now();
    }
}
