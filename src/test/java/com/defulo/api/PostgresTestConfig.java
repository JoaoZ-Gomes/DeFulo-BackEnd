package com.defulo.api;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Banco descartável para os testes. Substitui qualquer conexão configurada,
 * inclusive a do .env, então os testes nunca tocam em um banco real.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfig {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withCommand("postgres", "-c", "fsync=off");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }
}
