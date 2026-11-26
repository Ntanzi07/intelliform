package br.com.intelliform.core.auth.adapter.in.web;

import br.com.intelliform.core.auth.application.port.in.AutenticacaoUseCase;
import br.com.intelliform.core.auth.domain.Papel;
import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** Login e cadastro de conta. Acessado pelo gateway em /api/core/auth. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AutenticacaoUseCase autenticacao;

    public AuthController(AutenticacaoUseCase autenticacao) {
        this.autenticacao = autenticacao;
    }

    @PostMapping("/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return UsuarioResponse.de(autenticacao.registrar(request.nome(), request.email(), request.senha()));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Sessao sessao = autenticacao.entrar(request.email(), request.senha());
        return new LoginResponse(sessao.token(), sessao.expiraEm(), UsuarioResponse.de(sessao.usuario()));
    }

    public record RegistroRequest(@NotBlank String nome, @NotBlank @Email String email, @NotBlank String senha) {
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String senha) {
    }

    public record UsuarioResponse(UUID id, String nome, String email, Papel papel) {
        static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getPapel());
        }
    }

    public record LoginResponse(String token, Instant expiraEm, UsuarioResponse usuario) {
    }
}
