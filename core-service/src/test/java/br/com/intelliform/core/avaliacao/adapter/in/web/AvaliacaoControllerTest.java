package br.com.intelliform.core.avaliacao.adapter.in.web;

import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.avaliacao.domain.ClassificadorIndisponivelException;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.curso.domain.Nivel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AvaliacaoController.class)
class AvaliacaoControllerTest {

    private static final String JSON = """
            {"area":"Dados","notaTeorica":70,"notaPratica":80,"cursosConcluidos":2,"autoavaliacao":4}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AvaliarCompetenciaUseCase avaliar;

    private final UUID colaboradorId = UUID.randomUUID();

    @Test
    void postRetornaONivelClassificado() throws Exception {
        var avaliacao = new Avaliacao(UUID.randomUUID(), colaboradorId, new RespostasAvaliacao("Dados", 3, 70, 80, 2, 4),
                Nivel.INTERMEDIARIO, 0.72, "v1", Instant.now());
        when(avaliar.avaliar(eq(colaboradorId), any())).thenReturn(avaliacao);

        mockMvc.perform(post("/colaboradores/{id}/avaliacoes", colaboradorId)
                        .contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nivel").value("INTERMEDIARIO"))
                .andExpect(jsonPath("$.anosExperiencia").value(3));
    }

    @Test
    void mlForaDoArRetorna503() throws Exception {
        when(avaliar.avaliar(eq(colaboradorId), any()))
                .thenThrow(new ClassificadorIndisponivelException("Serviço de classificação indisponível no momento", null));

        mockMvc.perform(post("/colaboradores/{id}/avaliacoes", colaboradorId)
                        .contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void autoavaliacaoForaDaEscalaRetorna400() throws Exception {
        mockMvc.perform(post("/colaboradores/{id}/avaliacoes", colaboradorId)
                        .contentType(MediaType.APPLICATION_JSON).content(JSON.replace("\"autoavaliacao\":4", "\"autoavaliacao\":9")))
                .andExpect(status().isBadRequest());
    }
}
