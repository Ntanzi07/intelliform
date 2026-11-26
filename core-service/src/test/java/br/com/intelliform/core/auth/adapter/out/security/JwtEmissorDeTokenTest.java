package br.com.intelliform.core.auth.adapter.out.security;

import br.com.intelliform.core.auth.domain.Papel;
import br.com.intelliform.core.auth.domain.Sessao;
import br.com.intelliform.core.auth.domain.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtEmissorDeTokenTest {

    private static final String SEGREDO = "segredo-de-teste-com-pelo-menos-32-caracteres";

    @Test
    void tokenDeveCarregarIdEPapelDoUsuario() {
        Usuario usuario = Usuario.novo("Ana", "ana@empresa.com", "HASH", Papel.GESTOR);
        Sessao sessao = new JwtEmissorDeToken(SEGREDO, Duration.ofHours(1)).emitir(usuario);

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SEGREDO.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(sessao.token()).getPayload();

        assertThat(claims.getSubject()).isEqualTo(usuario.getId().toString());
        assertThat(claims.get("papel", String.class)).isEqualTo("GESTOR");
        assertThat(claims.getIssuer()).isEqualTo("intelliform");
        assertThat(claims.getExpiration().toInstant()).isEqualTo(sessao.expiraEm().truncatedTo(java.time.temporal.ChronoUnit.SECONDS));
    }

    @Test
    void tokenAssinadoComOutroSegredoDeveSerRejeitado() {
        Usuario usuario = Usuario.novo("Ana", "ana@empresa.com", "HASH", Papel.COLABORADOR);
        String token = new JwtEmissorDeToken(SEGREDO, Duration.ofHours(1)).emitir(usuario).token();
        String outroSegredo = "outro-segredo-diferente-com-mais-de-32-caracteres";

        assertThatThrownBy(() -> Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(outroSegredo.getBytes(StandardCharsets.UTF_8)))
                .build().parseSignedClaims(token))
                .isInstanceOf(SignatureException.class);
    }
}
