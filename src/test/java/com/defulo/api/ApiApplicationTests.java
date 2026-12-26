package com.defulo.api;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.defulo.api.infrastructure.config.DataInitializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@Import(PostgresTestConfig.class)
@ActiveProfiles({"test", "prod"})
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
