package br.com.intelliform.core.colaborador.adapter.in.web;

import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.application.port.in.GerenciarColaboradorUseCase;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.Pagina;
import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ColaboradorController.class)
class ColaboradorControllerTest {

    private static final String JSON_VALIDO = """
            {"nome":"Ana","email":"ana@empresa.com","cargo":"Dev","departamento":"TI","anosExperiencia":2}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GerenciarColaboradorUseCase gerenciar;

    @MockitoBean
    private ConsultarColaboradorUseCase consultar;

    @Test
    void postDeveCriarERetornarLocation() throws Exception {
        Colaborador criado = Colaborador.novo("Ana", "ana@empresa.com", "Dev", "TI", 2);
        when(gerenciar.cadastrar(any())).thenReturn(criado);

        mockMvc.perform(post("/colaboradores").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/colaboradores/" + criado.getId()))
                .andExpect(jsonPath("$.email").value("ana@empresa.com"));
    }

    @Test
    void postComCamposFaltandoDeveRetornar400() throws Exception {
        mockMvc.perform(post("/colaboradores").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Ana\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postComEmailDuplicadoDeveRetornar409() throws Exception {
        when(gerenciar.cadastrar(any())).thenThrow(new ConflitoException("duplicado"));

        mockMvc.perform(post("/colaboradores").contentType(MediaType.APPLICATION_JSON).content(JSON_VALIDO))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("duplicado"));
    }

    @Test
    void getInexistenteDeveRetornar404() throws Exception {
        UUID id = UUID.randomUUID();
        when(consultar.buscarPorId(id)).thenThrow(new RecursoNaoEncontradoException("Colaborador", id));

        mockMvc.perform(get("/colaboradores/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void listarDeveRetornarPaginaComTotalDePaginas() throws Exception {
        Colaborador c = Colaborador.novo("Ana", "ana@empresa.com", "Dev", "TI", 2);
        when(consultar.listar("ana", 0, 20)).thenReturn(new Pagina<>(List.of(c), 0, 20, 41));

        mockMvc.perform(get("/colaboradores").param("busca", "ana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].nome").value("Ana"))
                .andExpect(jsonPath("$.total").value(41))
                .andExpect(jsonPath("$.totalPaginas").value(3));
    }
}
