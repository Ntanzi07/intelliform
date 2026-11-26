package br.com.intelliform.core.recomendacao.adapter.out.rag;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.MotorIndisponivelException;
import br.com.intelliform.core.recomendacao.domain.PerfilRecomendacao;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RagServiceMotorTest {

    private static final String URL = "http://rag-service:8001/v1/recomendar";

    private final Curso java = Curso.novo("APIs REST com Spring Boot", "REST e JPA", "Programação", Nivel.INTERMEDIARIO, 32);
    private final PerfilRecomendacao perfil =
            new PerfilRecomendacao("Dev Pleno", "Tecnologia", 4, Nivel.INTERMEDIARIO, "Programação");

    private MockRestServiceServer servidorRag;
    private RagServiceMotor motor;
    private CircuitBreaker circuito;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://rag-service:8001");
        servidorRag = MockRestServiceServer.bindTo(builder).build();
        circuito = new RagServiceConfig().ragCircuitBreaker(Duration.ofSeconds(30));
        motor = new RagServiceMotor(builder.build(), circuito);
    }

    @Test
    void enviaPerfilSemDadosPessoaisEConverteARespostaV1() {
        servidorRag.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.perfil.nivel").value("INTERMEDIARIO"))
                .andExpect(jsonPath("$.perfil.nome").doesNotExist())
                .andExpect(jsonPath("$.cursos[0].titulo").value("APIs REST com Spring Boot"))
                .andRespond(withSuccess("""
                        {"recomendacoes":[{"cursoId":"%s","titulo":"APIs REST com Spring Boot",
                          "justificativa":"Indicado pela trilha [1].","pontuacao":0.9,
                          "fontes":[{"documento":"Trilha de Tecnologia","secao":"Nível intermediário","trecho":"..."}]},
                         {"cursoId":"id-que-nao-existe","titulo":"Inventado","justificativa":"x","pontuacao":0.1,"fontes":[]}],
                         "geradoPor":"llm","modelo":"qwen2.5:1.5b","trechosUsados":4,"tempoMs":1200}
                        """.formatted(java.getId()), MediaType.APPLICATION_JSON));

        List<CursoRecomendado> itens = motor.recomendar(perfil, List.of(java), 3);

        assertThat(itens).hasSize(1); // curso fora do catálogo é descartado
        assertThat(itens.getFirst().curso()).isSameAs(java);
        assertThat(itens.getFirst().fontes().getFirst().secao()).isEqualTo("Nível intermediário");
    }

    @Test
    void erroNoRagViraMotorIndisponivel() {
        servidorRag.expect(requestTo(URL)).andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> motor.recomendar(perfil, List.of(java), 3))
                .isInstanceOf(MotorIndisponivelException.class);
    }

    @Test
    void rnf04_depoisDeFalhasOCircuitoAbreEParaDeChamarOServico() {
        servidorRag.expect(ExpectedCount.times(2), requestTo(URL)).andRespond(withServiceUnavailable());

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> motor.recomendar(perfil, List.of(java), 3))
                    .isInstanceOf(MotorIndisponivelException.class);
        }
        assertThat(motor.estado()).containsEntry("circuito", "OPEN");

        // Terceira chamada: o circuito está aberto, falha na hora sem tocar no rag-service.
        assertThatThrownBy(() -> motor.recomendar(perfil, List.of(java), 3))
                .isInstanceOf(MotorIndisponivelException.class)
                .hasMessageContaining("Circuito aberto");
        servidorRag.verify(); // exatamente 2 chamadas chegaram ao servidor
        assertThat(motor.estado()).containsEntry("chamadasBloqueadas", 1L);
    }
}
