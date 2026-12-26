package com.defulo.api;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import com.defulo.api.infrastructure.config.DataInitializer;

@SpringBootTest
@ActiveProfiles("prod")
class ApiApplicationTests {

	@Autowired
	private ApplicationContext context;

	@Test
	void contextLoads() {
	}

	@Test
	void naoCriaUsuariosDeTesteForaDoProfileDev() {
		assertFalse(context.getBeanNamesForType(DataInitializer.class).length > 0);
	}

}
