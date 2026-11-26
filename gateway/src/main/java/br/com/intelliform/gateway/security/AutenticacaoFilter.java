package br.com.intelliform.gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * RNF03 no ponto único de entrada.
 *
 * <ol>
 *   <li>Remove qualquer cabeçalho X-Usuario-* vindo de fora (ninguém se passa por outro usuário).</li>
 *   <li>Rotas públicas passam direto.</li>
 *   <li>Valida o JWT (401 se ausente, inválido ou expirado).</li>
 *   <li>Confere o papel exigido pela rota (403).</li>
 *   <li>Repassa id, nome, e-mail e papel aos serviços internos em cabeçalhos confiáveis.</li>
 * </ol>
 */
@Component
public class AutenticacaoFilter implements GlobalFilter, Ordered {

    public static final String CABECALHO_ID = "X-Usuario-Id";
    public static final String CABECALHO_NOME = "X-Usuario-Nome";
    public static final String CABECALHO_EMAIL = "X-Usuario-Email";
    public static final String CABECALHO_PAPEL = "X-Usuario-Papel";

    private final ValidadorJwt validador;
    private final RegrasDeAcesso regras;

    public AutenticacaoFilter(ValidadorJwt validador, RegrasDeAcesso regras) {
        this.validador = validador;
        this.regras = regras;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE; // antes do StripPrefix: as regras usam o caminho público /api/...
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest original = exchange.getRequest();
        ServerHttpRequest.Builder limpo = original.mutate().headers(h -> {
            h.remove(CABECALHO_ID);
            h.remove(CABECALHO_NOME);
            h.remove(CABECALHO_EMAIL);
            h.remove(CABECALHO_PAPEL);
        });

        if (original.getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange.mutate().request(limpo.build()).build());
        }
        Set<String> papeis = regras.papeisPara(original.getMethod(), original.getPath().value());
        if (papeis.isEmpty()) {
            return chain.filter(exchange.mutate().request(limpo.build()).build());
        }

        String autorizacao = original.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (autorizacao == null || !autorizacao.startsWith("Bearer ")) {
            return erro(exchange.getResponse(), HttpStatus.UNAUTHORIZED, "Faça login para acessar este recurso");
        }
        UsuarioToken usuario;
        try {
            usuario = validador.validar(autorizacao.substring(7));
        } catch (ValidadorJwt.TokenInvalidoException e) {
            return erro(exchange.getResponse(), HttpStatus.UNAUTHORIZED, e.getMessage());
        }
        if (!papeis.contains(usuario.papel())) {
            return erro(exchange.getResponse(), HttpStatus.FORBIDDEN,
                    "Seu perfil (" + usuario.papel() + ") não tem acesso a este recurso");
        }

        ServerHttpRequest autenticado = limpo.headers(h -> {
            h.set(CABECALHO_ID, usuario.id());
            h.set(CABECALHO_NOME, URLEncoder.encode(usuario.nome() == null ? "" : usuario.nome(), StandardCharsets.UTF_8));
            h.set(CABECALHO_EMAIL, usuario.email() == null ? "" : usuario.email());
            h.set(CABECALHO_PAPEL, usuario.papel());
        }).build();
        return chain.filter(exchange.mutate().request(autenticado).build());
    }

    private static Mono<Void> erro(ServerHttpResponse resposta, HttpStatus status, String detalhe) {
        resposta.setStatusCode(status);
        resposta.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        String corpo = "{\"status\":%d,\"title\":\"%s\",\"detail\":\"%s\"}"
                .formatted(status.value(), status.getReasonPhrase(), detalhe.replace("\"", "'"));
        return resposta.writeWith(Mono.just(resposta.bufferFactory().wrap(corpo.getBytes(StandardCharsets.UTF_8))));
    }
}
