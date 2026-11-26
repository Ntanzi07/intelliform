package br.com.intelliform.core.colaborador.application.service;

import br.com.intelliform.core.colaborador.application.port.in.DadosColaborador;
import br.com.intelliform.core.colaborador.application.port.out.ColaboradorRepository;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.Pagina;
import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ColaboradorServiceTest {

    @Mock
    private ColaboradorRepository repository;

    @InjectMocks
    private ColaboradorService service;

    private final DadosColaborador dados = new DadosColaborador("Ana", "ana@empresa.com", "Dev", "TI", 2);

    @Test
    void cadastrarDeveSalvarQuandoEmailEstaLivre() {
        when(repository.existePorEmail("ana@empresa.com")).thenReturn(false);
        when(repository.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        Colaborador salvo = service.cadastrar(dados);

        assertThat(salvo.getEmail()).isEqualTo("ana@empresa.com");
        verify(repository).salvar(any());
    }

    @Test
    void cadastrarDeveRecusarEmailDuplicado() {
        when(repository.existePorEmail("ana@empresa.com")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(dados)).isInstanceOf(ConflitoException.class);
        verify(repository, never()).salvar(any());
    }

    @Test
    void atualizarDeveFalharQuandoColaboradorNaoExiste() {
        UUID id = UUID.randomUUID();
        when(repository.buscarPorId(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.atualizar(id, dados)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void atualizarSemTrocarEmailNaoVerificaDuplicidade() {
        Colaborador existente = Colaborador.novo("Ana", "ana@empresa.com", "Dev", "TI", 1);
        when(repository.buscarPorId(existente.getId())).thenReturn(Optional.of(existente));
        when(repository.salvar(any())).thenAnswer(inv -> inv.getArgument(0));

        Colaborador atualizado = service.atualizar(existente.getId(), dados);

        assertThat(atualizado.getAnosExperiencia()).isEqualTo(2);
        verify(repository, never()).existePorEmail(anyString());
    }

    @Test
    void listarDeveLimitarTamanhoDaPagina() {
        when(repository.listar("", 0, 100)).thenReturn(new Pagina<>(List.of(), 0, 100, 0));

        service.listar(null, -3, 5000);

        verify(repository).listar("", 0, 100);
    }

    @Test
    void removerDeveFalharQuandoNaoExiste() {
        UUID id = UUID.randomUUID();
        when(repository.buscarPorId(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.remover(id)).isInstanceOf(RecursoNaoEncontradoException.class);
        verify(repository, never()).remover(id);
    }
}
