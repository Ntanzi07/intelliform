package br.com.intelliform.core.treinamento.adapter.in.web;

import br.com.intelliform.core.treinamento.application.port.in.AcompanharTreinamentoUseCase;
import br.com.intelliform.core.treinamento.application.port.in.SolicitarTreinamentoUseCase;
import br.com.intelliform.core.treinamento.domain.SolicitacaoTreinamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TreinamentoController.class)
class TreinamentoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SolicitarTreinamentoUseCase solicitar;
    @MockitoBean
    private AcompanharTreinamentoUseCase acompanhar;

    @Test
    void postRetorna202AcceptedComLocation() throws Exception {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("Retreino", 2000, "Nathan");
        when(solicitar.solicitar("Retreino", 2000, "Nathan")).thenReturn(s);

        mockMvc.perform(post("/treinamentos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Retreino\",\"quantidadeAmostras\":2000,\"solicitadoPor\":\"Nathan\"}"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", "http://localhost/treinamentos/" + s.getId()))
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andExpect(jsonPath("$.naFila").value(false));
    }

    @Test
    void postComPoucasAmostrasRetorna400() throws Exception {
        mockMvc.perform(post("/treinamentos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricao\":\"Retreino\",\"quantidadeAmostras\":10,\"solicitadoPor\":\"Nathan\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void detalheTrazALinhaDoTempo() throws Exception {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("Retreino", 2000, "Nathan");
        when(acompanhar.buscar(s.getId())).thenReturn(s);

        mockMvc.perform(get("/treinamentos/{id}", s.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventos[0].status").value("PENDENTE"));
    }
}
