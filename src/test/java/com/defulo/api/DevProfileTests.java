package com.defulo.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.defulo.api.features.usuario.repository.UsuarioRepository;
import com.defulo.api.infrastructure.security.TokenService;

@SpringBootTest
@ActiveProfiles("dev")
class DevProfileTests {

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private TokenService tokenService;

	@Test
	void criaUsuarioDeTesteEGeraTokenValido() {
		var admin = usuarioRepository.findByEmail("admin@defulo.com");
		assertTrue(admin.isPresent());
		String token = tokenService.gerarToken(admin.get());
		assertFalse(token.isBlank());
		assertEquals("admin@defulo.com", tokenService.getSubject(token));
	}

}
