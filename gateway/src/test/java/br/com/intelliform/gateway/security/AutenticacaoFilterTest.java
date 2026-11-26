package br.com.intelliform.gateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AutenticacaoFilterTest {

    private static final String SEGREDO = "segredo-de-teste-com-pelo-menos-32-caracteres";

    private final AutenticacaoFilter filtro = new AutenticacaoFilter(new ValidadorJwt(SEGREDO), new RegrasDeAcesso());
    private final AtomicReference<ServerWebExchange> repassado = new AtomicReference<>();
    private final GatewayFilterChain cadeia = exchange -> {
        repassado.set(exchange);
        return Mono.empty();
    };

    private static String token(String papel, String segredo, Instant expira) {
        return Jwts.builder().issuer("intelliform").subject("user-1").claim("nome", "Ana Souza")
                .claim("email", "ana@empresa.com").claim("papel", papel).expiration(Date.from(expira))
                .signWith(Keys.hmacShaKeyFor(segredo.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private MockServerWebExchange chamar(MockServerHttpRequest.BaseBuilder<?> requisicao) {
        MockServerWebExchange exchange = MockServerWebExchange.from(requisicao);
        filtro.filter(exchange, cadeia).block();
        return exchange;
    }

    @Test
    void semTokenRetorna401() {
        var exchange = chamar(MockServerHttpRequest.get("/api/core/colaboradores"));
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(repassado.get()).isNull();
    }

    @Test
    void tokenExpiradoOuDeOutroSegredoRetorna401() {
        var expirado = chamar(MockServerHttpRequest.get("/api/core/cursos")
                .header("Authorization", "Bearer " + token("ADMIN", SEGREDO, Instant.now().minusSeconds(60))));
        var falsificado = chamar(MockServerHttpRequest.get("/api/core/cursos").header("Authorization",
                "Bearer " + token("ADMIN", "outro-segredo-qualquer-com-mais-de-32-chars", Instant.now().plusSeconds(60))));

        assertThat(expirado.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(falsificado.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void colaboradorNaoAcessaDadosDeOutrosColaboradores() {
        var exchange = chamar(MockServerHttpRequest.get("/api/core/colaboradores")
                .header("Authorization", "Bearer " + token("COLABORADOR", SEGREDO, Instant.now().plusSeconds(60))));
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void tokenValidoRepassaUsuarioEIgnoraCabecalhoForjado() {
        chamar(MockServerHttpRequest.get("/api/core/colaboradores")
                .header("Authorization", "Bearer " + token("GESTOR", SEGREDO, Instant.now().plusSeconds(60)))
                .header(AutenticacaoFilter.CABECALHO_PAPEL, "ADMIN"));

        var cabecalhos = repassado.get().getRequest().getHeaders();
        assertThat(cabecalhos.get(AutenticacaoFilter.CABECALHO_PAPEL)).containsExactly("GESTOR");
        assertThat(cabecalhos.getFirst(AutenticacaoFilter.CABECALHO_ID)).isEqualTo("user-1");
        assertThat(cabecalhos.getFirst(AutenticacaoFilter.CABECALHO_NOME)).isEqualTo("Ana+Souza");
    }

    @Test
    void rotaPublicaPassaSemTokenMasSemCabecalhosDeUsuario() {
        chamar(MockServerHttpRequest.post("/api/core/auth/login").header(AutenticacaoFilter.CABECALHO_PAPEL, "ADMIN"));
        assertThat(repassado.get().getRequest().getHeaders().containsKey(AutenticacaoFilter.CABECALHO_PAPEL)).isFalse();
    }
}
