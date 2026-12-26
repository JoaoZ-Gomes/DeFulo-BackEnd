package com.defulo.api.features.evento.mapper;

import com.defulo.api.features.evento.dto.request.EventoCreateRequestDTO;
import com.defulo.api.features.evento.dto.request.EventoUpdateRequestDTO;
import com.defulo.api.features.evento.dto.response.EventoResponseDTO;
import com.defulo.api.features.evento.model.Aplicacao;
import com.defulo.api.features.evento.model.EventoManejo;
import com.defulo.api.features.evento.model.TipoEvento;
import com.defulo.api.features.rtv.model.Rtv;
import com.defulo.api.features.talhao.model.Talhao;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class EventoMapper {

    /** Data, talhão, safra e RTV são definidos no service. */
    public EventoManejo toEntity(EventoCreateRequestDTO dto) {
        EventoManejo evento = new EventoManejo();
        evento.setNome(dto.nome());
        evento.setDescricao(dto.descricao());
        evento.setTipo(dto.tipo());
        evento.setQuantidadeValor(dto.quantidadeValor());
        evento.setQuantidadeUnidade(dto.quantidadeUnidade());
        evento.setQuantidadeInformada(dto.quantidadeInformada());
        evento.setResponsavel(dto.responsavel());
        evento.setStatus(dto.status());
        definirCusto(evento, dto.custo());
        definirAplicacao(evento, dto.aplicacao());
        return evento;
    }

    public EventoResponseDTO toResponseDTO(EventoManejo entity) {
        Talhao talhao = entity.getTalhao();
        Rtv rtv = entity.getRtv();
        return new EventoResponseDTO(
                entity.getId(),
                entity.getNome(),
                entity.getDescricao(),
                entity.getData(),
                entity.getTipo(),
                entity.getQuantidadeValor(),
                entity.getQuantidadeUnidade(),
                entity.getQuantidadeInformada(),
                entity.getResponsavel(),
                entity.getStatus(),
                entity.getAplicacao(),
                entity.getCusto(),
                entity.getSafra() != null ? entity.getSafra().getId() : null,
                talhao != null ? talhao.getId() : null,
                talhao != null ? talhao.getNumero() : null,
                rtv != null ? rtv.getId() : null,
                rtv != null ? rtv.getNome() : null
        );
    }

    /** Atualização parcial: só os campos informados mudam. */
    public void updateEntityFromDTO(EventoUpdateRequestDTO dto, EventoManejo entity) {
        if (dto.nome() != null) {
            entity.setNome(dto.nome());
        }
        if (dto.descricao() != null) {
            entity.setDescricao(dto.descricao());
        }
        if (dto.quantidadeValor() != null) {
            entity.setQuantidadeValor(dto.quantidadeValor());
        }
        if (dto.quantidadeUnidade() != null) {
            entity.setQuantidadeUnidade(dto.quantidadeUnidade());
        }
        if (dto.quantidadeInformada() != null) {
            entity.setQuantidadeInformada(dto.quantidadeInformada());
        }
        if (dto.responsavel() != null) {
            entity.setResponsavel(dto.responsavel());
        }
        if (dto.status() != null) {
            entity.setStatus(dto.status());
        }
        if (dto.custo() != null) {
            definirCusto(entity, dto.custo());
        }
        if (dto.tipo() != null) {
            entity.setTipo(dto.tipo());
        }
        definirAplicacao(entity, dto.aplicacao() != null ? dto.aplicacao() : entity.getAplicacao());
    }

    private static void definirCusto(EventoManejo evento, BigDecimal custo) {
        evento.setCusto(custo == null || custo.signum() == 0 ? null : custo);
    }

    /** Se o tipo mudar para outro, os produtos informados antes deixam de valer. */
    private static void definirAplicacao(EventoManejo evento, Aplicacao aplicacao) {
        evento.setAplicacao(evento.getTipo() == TipoEvento.APLICACAO ? aplicacao : null);
    }
}
