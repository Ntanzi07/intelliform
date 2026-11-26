package br.com.intelliform.core.recomendacao.adapter.in.web;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.recomendacao.application.port.in.RecomendarCursosUseCase;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.Recomendacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecomendacaoController.class)
class RecomendacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecomendarCursosUseCase recomendar;

    @Test
    void devolveOrigemAvisoECursosComFonte() throws Exception {
        UUID id = UUID.randomUUID();
        Curso curso = Curso.novo("APIs REST com Spring Boot", "x", "Programação", Nivel.INTERMEDIARIO, 32);
        var item = new CursoRecomendado(curso, "Curso do seu nível.",
                List.of(new CursoRecomendado.Fonte("Política", "Como escolher os cursos")));
        when(recomendar.recomendar(id)).thenReturn(new Recomendacao(Nivel.INTERMEDIARIO, "Programação",
                Recomendacao.Origem.REGRA_BASICA, "IA indisponível", List.of(item)));

        mockMvc.perform(get("/colaboradores/{id}/recomendacoes", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origem").value("REGRA_BASICA"))
                .andExpect(jsonPath("$.aviso").value("IA indisponível"))
                .andExpect(jsonPath("$.itens[0].titulo").value("APIs REST com Spring Boot"))
                .andExpect(jsonPath("$.itens[0].fontes[0].secao").value("Como escolher os cursos"));
    }

    @Test
    void estadoDaIaMostraOCircuito() throws Exception {
        when(recomendar.estadoDaIa()).thenReturn(Map.of("circuito", "CLOSED"));

        mockMvc.perform(get("/recomendacoes/ia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.circuito").value("CLOSED"));
    }
}
