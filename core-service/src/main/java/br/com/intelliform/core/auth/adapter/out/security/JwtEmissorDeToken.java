package br.com.intelliform.core.auth.adapter.out.security;

import br.com.intelliform.core.auth.application.port.out.EmissorDeToken;
import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Emite JWT assinado com HS256. O gateway valida o mesmo segredo (JWT_SECRET) e repassa
 * o id e o papel do usuário aos serviços internos.
 */
@Component
public class JwtEmissorDeToken implements EmissorDeToken {

    public static final String EMISSOR = "intelliform";

    private final SecretKey chave;
    private final Duration validade;

    public JwtEmissorDeToken(@Value("${intelliform.jwt.secret}") String segredo,
                             @Value("${intelliform.jwt.validade:PT8H}") Duration validade) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
        this.validade = validade;
    }

    @Override
    public Sessao emitir(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(validade);
        String token = Jwts.builder()
                .issuer(EMISSOR)
                .subject(usuario.getId().toString())
                .claim("nome", usuario.getNome())
                .claim("email", usuario.getEmail())
                .claim("papel", usuario.getPapel().name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiraEm))
                .signWith(chave)
                .compact();
        return new Sessao(token, expiraEm, usuario);
    }
}
