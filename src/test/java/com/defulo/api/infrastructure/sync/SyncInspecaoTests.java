package com.defulo.api.infrastructure.sync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.defulo.api.PostgresTestConfig;
import com.defulo.api.features.engenheiro.model.Engenheiro;
import com.defulo.api.features.inspecao.repository.InspecaoRepository;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.sync.dto.SyncItemDTO;
import com.defulo.api.infrastructure.sync.dto.SyncItemResponseDTO;
import com.defulo.api.infrastructure.sync.dto.SyncPushRequestDTO;
import com.defulo.api.infrastructure.sync.service.SyncService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(PostgresTestConfig.class)
@ActiveProfiles({"test", "dev"})
@Transactional
class SyncInspecaoTests {

	@Autowired
	private SyncService syncService;
	@Autowired
	private InspecaoRepository inspecaoRepository;
	@Autowired
	private TalhaoRepository talhaoRepository;
	@Autowired
	private UsuarioRepository usuarioRepository;

	@AfterEach
	void limparLogin() {
		SecurityContextHolder.clearContext();
	}

	@Test
	void registraEngenheiroLogadoComoResponsavel() {
		Engenheiro engenheiro = new Engenheiro();
		engenheiro.setNome("Engenheira de Teste");
		engenheiro.setEmail(UUID.randomUUID() + "@teste.local");
		engenheiro.setSenha("x");
		engenheiro.setPerfil(Perfil.ENGENHEIRO);
		engenheiro = usuarioRepository.save(engenheiro);
		logar(engenheiro);

		String localId = UUID.randomUUID().toString();
		SyncItemResponseDTO resposta = enviarInspecao(localId);
		inspecaoRepository.flush();

		assertEquals("SUCCESS", resposta.getStatus(), resposta.getErrorMessage());
		var inspecao = inspecaoRepository.findByLocalId(localId).orElseThrow();
		assertEquals(engenheiro.getId(), inspecao.getEngenheiro().getId());
	}

	@Test
	void recusaInspecaoDeQuemNaoEEngenheiro() {
		logar(usuarioRepository.findByEmail("produtor@defulo.com").orElseThrow());

		String localId = UUID.randomUUID().toString();

		assertEquals("ERROR", enviarInspecao(localId).getStatus());
		assertTrue(inspecaoRepository.findByLocalId(localId).isEmpty());
	}

	private void logar(Usuario usuario) {
		SecurityContextHolder.getContext().setAuthentication(
				new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities()));
	}

	private SyncItemResponseDTO enviarInspecao(String localId) {
		Talhao talhao = talhaoRepository.findAll().get(0);
		SyncItemDTO item = new SyncItemDTO();
		item.setLocalId(localId);
		item.setEntityType("INSPECAO");
		item.setOperation("CREATE");
		item.setChecksum("teste");
		item.setPayload(Map.of(
				"talhaoId", talhao.getId(),
				"fazendaId", talhao.getFazenda().getId()));
		SyncPushRequestDTO request = new SyncPushRequestDTO();
		request.setDeviceId("dispositivo-teste");
		request.setItems(List.of(item));
		return syncService.processPushSync(request).getItems().get(0);
	}

}
