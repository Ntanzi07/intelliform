package br.com.intelliform.core.curso.application.service;

import br.com.intelliform.core.curso.application.port.in.DadosCurso;
import br.com.intelliform.core.curso.application.port.in.FiltroCurso;
import br.com.intelliform.core.curso.application.port.out.CursoRepository;
import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.Pagina;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CursoServiceTest {

    @Mock
    private CursoRepository repository;

    @InjectMocks
    private CursoService service;

    private final DadosCurso dados = new DadosCurso("Java Básico", "Fundamentos", "Programação", Nivel.BASICO, 40);

    @Test
    void cadastrarDeveRecusarTituloDuplicado() {
        when(repository.existePorTitulo("Java Básico")).thenReturn(true);

        assertThatThrownBy(() -> service.cadastrar(dados)).isInstanceOf(ConflitoException.class);
        verify(repository, never()).salvar(any());
    }

    @Test
    void atualizarComTituloDeOutroCursoDeveFalhar() {
        Curso existente = Curso.novo("Python", "Fundamentos", "Dados", Nivel.BASICO, 20);
        when(repository.buscarPorId(existente.getId())).thenReturn(Optional.of(existente));
        when(repository.existePorTitulo("Java Básico")).thenReturn(true);

        assertThatThrownBy(() -> service.atualizar(existente.getId(), dados)).isInstanceOf(ConflitoException.class);
    }

    @Test
    void listarSemFiltroDeveUsarFiltroVazio() {
        when(repository.listar(any(), eq(0), eq(20))).thenReturn(new Pagina<>(List.of(), 0, 20, 0));

        Pagina<Curso> pagina = service.listar(null, 0, 20);

        assertThat(pagina.itens()).isEmpty();
        verify(repository).listar(new FiltroCurso(null, null, null), 0, 20);
    }
}
