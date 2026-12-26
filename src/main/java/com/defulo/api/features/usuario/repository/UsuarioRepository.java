package com.defulo.api.features.usuario.repository;

import com.defulo.api.features.usuario.model.Perfil;
import com.defulo.api.features.usuario.model.StatusCadastro;
import com.defulo.api.features.usuario.model.Usuario;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

    boolean existsByPerfil(Perfil perfil);

    Page<Usuario> findByStatusCadastro(StatusCadastro status, Pageable pageable);
}
