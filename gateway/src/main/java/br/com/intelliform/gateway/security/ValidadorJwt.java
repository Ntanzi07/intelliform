package br.com.intelliform.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/** Valida assinatura, emissor e validade do JWT emitido pelo core-service (mesmo JWT_SECRET). */
@Component
public class ValidadorJwt {

    private static final String EMISSOR = "intelliform";

    private final SecretKey chave;

    public ValidadorJwt(@Value("${intelliform.jwt.secret}") String segredo) {
        this.chave = Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8));
    }

    public UsuarioToken validar(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(chave).requireIssuer(EMISSOR).build()
                    .parseSignedClaims(token).getPayload();
            String papel = claims.get("papel", String.class);
            if (papel == null) {
                throw new TokenInvalidoException("Token sem papel");
            }
            return new UsuarioToken(claims.getSubject(), claims.get("nome", String.class),
                    claims.get("email", String.class), papel);
        } catch (JwtException | IllegalArgumentException e) {
            throw new TokenInvalidoException("Token inválido ou expirado");
        }
    }

    public static class TokenInvalidoException extends RuntimeException {
        public TokenInvalidoException(String mensagem) {
            super(mensagem);
        }
    }
}
