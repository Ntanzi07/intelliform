package br.com.intelliform.gateway.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

class RegrasDeAcessoTest {

    private final RegrasDeAcesso regras = new RegrasDeAcesso();

    @Test
    void loginEInfoSaoPublicos() {
        assertThat(regras.papeisPara(POST, "/api/core/auth/login")).isEmpty();
        assertThat(regras.papeisPara(GET, "/api/ml/info")).isEmpty();
    }

    @Test
    void colaboradorLeCursosMasNaoAltera() {
        assertThat(regras.papeisPara(GET, "/api/core/cursos")).contains("COLABORADOR");
        assertThat(regras.papeisPara(DELETE, "/api/core/cursos/123")).doesNotContain("COLABORADOR");
    }

    @Test
    void dadosPessoaisDeColaboradoresSoParaGestao() {
        assertThat(regras.papeisPara(GET, "/api/core/colaboradores")).containsExactlyInAnyOrder("ADMIN", "GESTOR");
        assertThat(regras.papeisPara(GET, "/api/core/colaboradores/1/avaliacoes")).doesNotContain("COLABORADOR");
    }

    @Test
    void todosConversamComOAgenteMasAuditoriaESoAdmin() {
        assertThat(regras.papeisPara(POST, "/api/agents/agente/conversar")).contains("COLABORADOR");
        assertThat(regras.papeisPara(GET, "/api/agents/auditoria")).containsExactly("ADMIN");
    }

    @Test
    void rotaNaoListadaFicaSoParaAdmin() {
        assertThat(regras.papeisPara(GET, "/api/core/qualquer-coisa-nova")).containsExactly("ADMIN");
        assertThat(regras.papeisPara(POST, "/api/ml/classify")).containsExactly("ADMIN");
    }
}
