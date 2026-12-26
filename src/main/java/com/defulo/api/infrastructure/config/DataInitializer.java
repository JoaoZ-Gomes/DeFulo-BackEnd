package com.defulo.api.infrastructure.config;

import com.defulo.api.features.fazenda.model.Fazenda;
import com.defulo.api.features.fazenda.repository.FazendaRepository;
import com.defulo.api.features.produtor.model.Produtor;
import com.defulo.api.features.talhao.model.Talhao;
import com.defulo.api.features.talhao.repository.TalhaoRepository;
import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.Usuario;
import com.defulo.api.features.usuario.repository.UsuarioRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Usuários e dados de teste. Só existe no profile "dev"; nunca roda em produção. */
@Slf4j
@Configuration
@Profile("dev")
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(
            UsuarioRepository repository,
            FazendaRepository fazendaRepository,
            TalhaoRepository talhaoRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            // Criar Admin
            if (repository.findByEmail("admin@defulo.com").isEmpty()) {
                Usuario admin = new Usuario();
                admin.setNome("Administrador DeFulo");
                admin.setEmail("admin@defulo.com");
                admin.setSenha(passwordEncoder.encode("admin123"));
                admin.setPerfil(Perfil.ADM);
                repository.save(admin);
                log.info("Administrador de teste criado: admin@defulo.com");
            }

            // Criar Produtor e Fazenda de teste
            if (repository.findByEmail("produtor@defulo.com").isEmpty()) {
                Produtor produtor = new Produtor();
                produtor.setNome("Carlos Silva");
                produtor.setEmail("produtor@defulo.com");
                produtor.setSenha(passwordEncoder.encode("demo"));
                produtor.setPerfil(Perfil.PRODUTOR);
                produtor.setPropriedade("Fazenda Boa Vista");
                produtor.setAreaTotal(150.0);
                produtor = repository.save(produtor);

                Fazenda fazenda = new Fazenda();
                fazenda.setNome("Fazenda Boa Vista");
                fazenda.setAreaTotal(BigDecimal.valueOf(150.0));
                fazenda.setCultura("Soja");
                fazenda.setProdutor(produtor);
                fazenda = fazendaRepository.save(fazenda);

                Talhao talhao = new Talhao();
                talhao.setNumero("01");
                talhao.setArea(50.0);
                talhao.setCultura("Soja");
                talhao.setDataPlantio(LocalDate.now().minusMonths(2));
                talhao.setLimiteCriticoUmidade(40.0);
                talhao.setFazenda(fazenda);
                talhaoRepository.save(talhao);

                log.info("Dados de teste criados: produtor@defulo.com");
            }
        };
    }
}
