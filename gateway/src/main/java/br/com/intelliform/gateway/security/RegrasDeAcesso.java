package br.com.intelliform.gateway.security;

import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;

import java.util.List;
import java.util.Set;

/**
 * Quem pode acessar o quê (RNF03). A primeira regra que casar vale.
 *
 * <p>Princípio do menor privilégio: o que não estiver listado só o ADMIN acessa.
 * Dados pessoais de colaboradores ficam restritos a ADMIN e GESTOR.
 */
@Component
public class RegrasDeAcesso {

    public static final Set<String> PUBLICO = Set.of();
    private static final Set<String> ADMIN = Set.of("ADMIN");
    private static final Set<String> GESTAO = Set.of("ADMIN", "GESTOR");
    private static final Set<String> TODOS = Set.of("ADMIN", "GESTOR", "COLABORADOR");

    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    private static final List<Regra> REGRAS = List.of(
            // públicas
            new Regra(HttpMethod.POST, "/api/core/auth/login", PUBLICO),
            new Regra(HttpMethod.POST, "/api/core/auth/registrar", PUBLICO),
            new Regra(HttpMethod.GET, "/api/*/info", PUBLICO),
            // catálogo de cursos: todos leem, gestão altera
            new Regra(HttpMethod.GET, "/api/core/cursos/**", TODOS),
            new Regra(null, "/api/core/cursos/**", GESTAO),
            // dados pessoais e operação: só gestão
            new Regra(null, "/api/core/colaboradores/**", GESTAO),
            new Regra(null, "/api/core/treinamentos/**", GESTAO),
            new Regra(null, "/api/core/recomendacoes/**", GESTAO),
            // agentes: todos conversam (as ferramentas são filtradas pelo papel dentro do agent-service)
            new Regra(HttpMethod.POST, "/api/agents/agente/**", TODOS),
            new Regra(null, "/api/agents/propostas/**", GESTAO),
            new Regra(null, "/api/agents/acompanhamentos/**", GESTAO),
            new Regra(null, "/api/agents/auditoria/**", ADMIN),
            // serviços de IA chamados direto (teste de carga, depuração): só ADMIN
            new Regra(null, "/api/ml/**", ADMIN),
            new Regra(null, "/api/rag/**", ADMIN));

    /** @return papéis aceitos; vazio = rota pública */
    public Set<String> papeisPara(HttpMethod metodo, String caminho) {
        return REGRAS.stream()
                .filter(r -> (r.metodo() == null || r.metodo().equals(metodo)) && MATCHER.match(r.padrao(), caminho))
                .findFirst()
                .map(Regra::papeis)
                .orElse(ADMIN);
    }

    record Regra(HttpMethod metodo, String padrao, Set<String> papeis) {
    }
}
