package br.com.intelliform.agent.adapter.in.web;

import br.com.intelliform.agent.application.service.AgenteService;
import br.com.intelliform.agent.application.service.ConsultasService;
import br.com.intelliform.agent.application.service.PropostaService;
import br.com.intelliform.agent.domain.AcessoNegadoException;
import br.com.intelliform.agent.domain.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AgenteController.class)
@Import({UsuarioDoGateway.class, WebConfig.class})
class AgenteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgenteService agente;
    @MockitoBean
    private PropostaService propostas;
    @MockitoBean
    private ConsultasService consultas;

    @Test
    void semCabecalhosDoGatewayRetorna401() throws Exception {
        mockMvc.perform(post("/agente/conversar").contentType(MediaType.APPLICATION_JSON).content("{\"mensagem\":\"oi\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioDoGatewayChegaAoAgenteComNomeDecodificado() throws Exception {
        when(agente.conversar(argThat(u -> u.nome().equals("Ana Souza") && u.papel() == UsuarioAutenticado.Papel.GESTOR),
                any(), eq("oi"))).thenReturn(new AgenteService.RespostaDoAgente("Olá!", List.of(), List.of(), Set.of("listarCatalogoDeCursos")));

        mockMvc.perform(post("/agente/conversar").contentType(MediaType.APPLICATION_JSON).content("{\"mensagem\":\"oi\"}")
                        .header("X-Usuario-Id", "u1").header("X-Usuario-Nome", "Ana+Souza").header("X-Usuario-Papel", "GESTOR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resposta").value("Olá!"));
    }

    @Test
    void aprovarPropostaDeOutraPessoaRetorna403() throws Exception {
        UUID id = UUID.randomUUID();
        when(propostas.aprovar(eq(id), any())).thenThrow(new AcessoNegadoException("Só quem pediu"));

        mockMvc.perform(post("/propostas/{id}/aprovar", id)
                        .header("X-Usuario-Id", "u2").header("X-Usuario-Papel", "GESTOR"))
                .andExpect(status().isForbidden());
    }
}
