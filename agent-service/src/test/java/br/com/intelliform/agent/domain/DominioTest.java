package br.com.intelliform.agent.domain;

import br.com.intelliform.agent.domain.UsuarioAutenticado.Papel;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DominioTest {

    private final UsuarioAutenticado gestora = new UsuarioAutenticado("u1", "Giulia", "g@x.com", Papel.GESTOR);
    private final UsuarioAutenticado outroGestor = new UsuarioAutenticado("u2", "Marisol", "m@x.com", Papel.GESTOR);
    private final UsuarioAutenticado admin = new UsuarioAutenticado("u3", "Nathan", "n@x.com", Papel.ADMIN);

    // ---------- RNF03: política de ferramentas

    @Test
    void colaboradorSoUsaOCatalogoDeCursos() {
        assertThat(PoliticaDeFerramentas.permitidasPara(Papel.COLABORADOR))
                .containsExactly(PoliticaDeFerramentas.LISTAR_CURSOS);
    }

    @Test
    void gestorConsultaPessoasMasNaoMexeNoModelo() {
        assertThat(PoliticaDeFerramentas.permite(Papel.GESTOR, PoliticaDeFerramentas.CONSULTAR_COLABORADOR)).isTrue();
        assertThat(PoliticaDeFerramentas.permite(Papel.GESTOR, PoliticaDeFerramentas.PROPOR_RETREINO)).isFalse();
    }

    @Test
    void adminUsaTodasEFerramentaDesconhecidaENegada() {
        assertThat(PoliticaDeFerramentas.permitidasPara(Papel.ADMIN)).hasSize(7);
        assertThat(PoliticaDeFerramentas.permite(Papel.ADMIN, "apagarBanco")).isFalse();
    }

    @Test
    void emailEMascaradoAntesDeIrParaOLlm() {
        assertThat(Mascaramento.email("ana.souza@empresa.com")).isEqualTo("a***@empresa.com");
        assertThat(Mascaramento.email(null)).isEqualTo("***");
    }

    // ---------- RF04: autorização do usuário

    private PropostaDeAcao proposta() {
        return PropostaDeAcao.nova(PropostaDeAcao.Tipo.AGENDAR_ACOMPANHAMENTO, "Agendar", Map.of(), gestora);
    }

    @Test
    void quemPediuPodeAprovar() {
        PropostaDeAcao p = proposta();
        p.registrarExecucao(gestora, true, "ok");
        assertThat(p.getStatus()).isEqualTo(PropostaDeAcao.Status.EXECUTADA);
        assertThat(p.getDecididaPor()).isEqualTo("Giulia");
    }

    @Test
    void outroGestorNaoPodeDecidirMasAdminPode() {
        assertThatThrownBy(() -> proposta().rejeitar(outroGestor)).isInstanceOf(AcessoNegadoException.class);

        PropostaDeAcao p = proposta();
        p.rejeitar(admin);
        assertThat(p.getStatus()).isEqualTo(PropostaDeAcao.Status.REJEITADA);
    }

    @Test
    void propostaJaDecididaNaoPodeSerDecididaDeNovo() {
        PropostaDeAcao p = proposta();
        p.rejeitar(gestora);
        assertThatThrownBy(() -> p.registrarExecucao(gestora, true, "ok")).isInstanceOf(RegraDeNegocioException.class);
    }
}
