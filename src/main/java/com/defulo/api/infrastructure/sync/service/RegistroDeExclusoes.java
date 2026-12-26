package com.defulo.api.infrastructure.sync.service;

import com.defulo.api.features.evento.model.EventoManejo;
import com.defulo.api.features.fazenda.model.Fazenda;
import com.defulo.api.features.inspecao.model.InspecaoCampo;
import com.defulo.api.features.safra.model.Safra;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.infrastructure.sync.model.SyncExclusao;
import com.defulo.api.infrastructure.sync.repository.SyncExclusaoRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Anota o que foi excluído e quem deve ser avisado no próximo pull. */
@Component
@RequiredArgsConstructor
public class RegistroDeExclusoes {

    private final SyncExclusaoRepository repository;

    public void registrar(Fazenda fazenda) {
        salvar(TipoEntidade.FAZENDA, fazenda.getId(), fazenda.getProdutor().getId(), null);
    }

    public void registrar(Talhao talhao) {
        salvar(TipoEntidade.TALHAO, talhao.getId(), talhao);
    }

    public void registrar(Safra safra) {
        salvar(TipoEntidade.SAFRA, safra.getId(), safra.getTalhao());
    }

    public void registrar(EventoManejo evento) {
        salvar(TipoEntidade.EVENTO, evento.getId(), evento.getTalhao());
    }

    public void registrar(InspecaoCampo inspecao) {
        salvar(TipoEntidade.INSPECAO_FITOSSANITARIA, inspecao.getId(), inspecao.getTalhao());
    }

    private void salvar(TipoEntidade tipo, Long id, Talhao talhao) {
        if (talhao == null) {
            salvar(tipo, id, null, null);
        } else {
            salvar(tipo, id, talhao.getFazenda().getProdutor().getId(), talhao.getId());
        }
    }

    private void salvar(TipoEntidade tipo, Long id, Long produtorId, Long talhaoId) {
        repository.save(new SyncExclusao(null, tipo.name(), id, produtorId, talhaoId, LocalDateTime.now()));
    }
}
