package com.defulo.api.features.auth;

import com.defulo.api.features.auth.dto.LoginRequest;
import com.defulo.api.features.auth.dto.LoginResponse;
import com.defulo.api.features.auth.dto.LogoutRequest;
import com.defulo.api.features.auth.dto.TokenRefreshRequest;
import com.defulo.api.features.auth.dto.TokenRefreshResponse;
import com.defulo.api.features.auth.dto.TrocaDeSenhaRequest;
import com.defulo.api.features.auth.service.SessaoService;
import com.defulo.api.features.auth.service.TrocaDeSenhaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Endpoints para autenticação e geração de JWT")
public class AutenticacaoController {

    private final SessaoService sessaoService;
    private final TrocaDeSenhaService trocaDeSenhaService;

    @PostMapping("/login")
    @Operation(
            summary = "Realizar login",
            description = "Autentica usuário com email e senha, retornando um token JWT válido por 2 horas."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login bem-sucedido",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))),
            @ApiResponse(responseCode = "401", description = "Email ou senha incorretos, ou cadastro ainda não aprovado"),
            @ApiResponse(responseCode = "429", description = "Muitas tentativas de login"),
            @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos")
    })
    public ResponseEntity<LoginResponse> login(@RequestBody @Valid LoginRequest dto, HttpServletRequest request) {
        return ResponseEntity.ok(sessaoService.entrar(dto, request.getRemoteAddr()));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar token JWT", description = "Gera um novo token de acesso a partir do refreshToken do login (30 dias) ou de um token ainda válido.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token renovado"),
            @ApiResponse(responseCode = "401", description = "Token inválido, expirado ou de usuário sem acesso")
    })
    public ResponseEntity<TokenRefreshResponse> renovar(@RequestBody TokenRefreshRequest dto) {
        return ResponseEntity.ok(sessaoService.renovar(dto));
    }

    @PostMapping("/logout")
    @Operation(summary = "Sair", description = "Encerra a sessão deste aparelho. As dos outros continuam.")
    @ApiResponse(responseCode = "204", description = "Sessão encerrada")
    public ResponseEntity<Void> sair(@RequestBody @Valid LogoutRequest dto) {
        sessaoService.sair(dto.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/senha")
    @Operation(summary = "Trocar a própria senha", description = "Exige a senha atual e desconecta os outros aparelhos.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Senha trocada. Renove o token de acesso em /api/auth/refresh"),
            @ApiResponse(responseCode = "400", description = "Senha atual incorreta ou senha nova inválida"),
            @ApiResponse(responseCode = "401", description = "Não autenticado"),
            @ApiResponse(responseCode = "429", description = "Muitas tentativas")
    })
    public ResponseEntity<Void> trocarSenha(@RequestBody @Valid TrocaDeSenhaRequest dto, HttpServletRequest request) {
        trocaDeSenhaService.trocar(dto, request.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }
}
