package br.com.intelliform.core.curso.application.service;

import br.com.intelliform.core.curso.application.port.in.ConsultarCursoUseCase;
import br.com.intelliform.core.curso.application.port.in.DadosCurso;
import br.com.intelliform.core.curso.application.port.in.FiltroCurso;
import br.com.intelliform.core.curso.application.port.in.GerenciarCursoUseCase;
import br.com.intelliform.core.curso.application.port.out.CursoRepository;
import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.Pagina;
import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class CursoService implements GerenciarCursoUseCase, ConsultarCursoUseCase {

    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final CursoRepository repository;

    public CursoService(CursoRepository repository) {
        this.repository = repository;
    }

    @Override
    public Curso cadastrar(DadosCurso dados) {
        Curso curso = Curso.novo(dados.titulo(), dados.descricao(), dados.area(), dados.nivel(), dados.cargaHoras());
        garantirTituloLivre(curso.getTitulo());
        return repository.salvar(curso);
    }

    @Override
    public Curso atualizar(UUID id, DadosCurso dados) {
        Curso curso = buscarPorId(id);
        String tituloAnterior = curso.getTitulo();
        curso.atualizar(dados.titulo(), dados.descricao(), dados.area(), dados.nivel(), dados.cargaHoras());
        if (!curso.getTitulo().equalsIgnoreCase(tituloAnterior)) {
            garantirTituloLivre(curso.getTitulo());
        }
        return repository.salvar(curso);
    }

    @Override
    public void remover(UUID id) {
        buscarPorId(id);
        repository.remover(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Curso buscarPorId(UUID id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso", id));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<Curso> listar(FiltroCurso filtro, int pagina, int tamanho) {
        FiltroCurso filtroValido = filtro == null ? new FiltroCurso(null, null, null) : filtro;
        return repository.listar(filtroValido, Math.max(pagina, 0), Math.clamp(tamanho, 1, TAMANHO_MAXIMO_PAGINA));
    }

    private void garantirTituloLivre(String titulo) {
        if (repository.existePorTitulo(titulo)) {
            throw new ConflitoException("Já existe curso com o título " + titulo);
        }
    }
}
