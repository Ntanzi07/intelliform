package br.com.intelliform.core.avaliacao.adapter.out.ml;

import br.com.intelliform.core.avaliacao.domain.ClassificadorIndisponivelException;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.avaliacao.domain.ResultadoClassificacao;
import br.com.intelliform.core.curso.domain.Nivel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MlServiceClassificadorTest {

    private MockRestServiceServer servidorMl;
    private MlServiceClassificador classificador;

    private final RespostasAvaliacao respostas = new RespostasAvaliacao("Dados", 3, 70, 80, 2, 4);

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://ml-service:8000");
        servidorMl = MockRestServiceServer.bindTo(builder).build();
        classificador = new MlServiceClassificador(builder.build());
    }

    @Test
    void enviaAsRespostasEmCamelCaseEConverteOResultado() {
        servidorMl.expect(requestTo("http://ml-service:8000/classify"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.anosExperiencia").value(3))
                .andExpect(jsonPath("$.notaPratica").value(80.0))
                .andRespond(withSuccess("""
                        {"nivel":"INTERMEDIARIO","confianca":0.72,
                         "probabilidades":{"BASICO":0.1,"INTERMEDIARIO":0.72,"AVANCADO":0.18},
                         "modeloVersao":"v1","tempoMs":3.1}
                        """, MediaType.APPLICATION_JSON));

        ResultadoClassificacao resultado = classificador.classificar(respostas);

        assertThat(resultado.nivel()).isEqualTo(Nivel.INTERMEDIARIO);
        assertThat(resultado.confianca()).isEqualTo(0.72);
        assertThat(resultado.probabilidades()).containsEntry("AVANCADO", 0.18);
        servidorMl.verify();
    }

    @Test
    void mlRespondendo503ViraClassificadorIndisponivel() {
        servidorMl.expect(requestTo("http://ml-service:8000/classify")).andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> classificador.classificar(respostas))
                .isInstanceOf(ClassificadorIndisponivelException.class)
                .hasMessageContaining("indisponível");
    }
}
