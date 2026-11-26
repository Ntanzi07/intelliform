package br.com.intelliform.core.colaborador.application.service;

import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.application.port.in.DadosColaborador;
import br.com.intelliform.core.colaborador.application.port.in.GerenciarColaboradorUseCase;
import br.com.intelliform.core.colaborador.application.port.out.ColaboradorRepository;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.shared.domain.ConflitoException;
import br.com.intelliform.core.shared.domain.Pagina;
import br.com.intelliform.core.shared.domain.RecursoNaoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class ColaboradorService implements GerenciarColaboradorUseCase, ConsultarColaboradorUseCase {

    private static final int TAMANHO_MAXIMO_PAGINA = 100;

    private final ColaboradorRepository repository;

    public ColaboradorService(ColaboradorRepository repository) {
        this.repository = repository;
    }

    @Override
    public Colaborador cadastrar(DadosColaborador dados) {
        Colaborador colaborador = Colaborador.novo(dados.nome(), dados.email(), dados.cargo(),
                dados.departamento(), dados.anosExperiencia());
        garantirEmailLivre(colaborador.getEmail());
        return repository.salvar(colaborador);
    }

    @Override
    public Colaborador atualizar(UUID id, DadosColaborador dados) {
        Colaborador colaborador = buscarPorId(id);
        String emailAnterior = colaborador.getEmail();
        colaborador.atualizar(dados.nome(), dados.email(), dados.cargo(), dados.departamento(), dados.anosExperiencia());
        if (!colaborador.getEmail().equals(emailAnterior)) {
            garantirEmailLivre(colaborador.getEmail());
        }
        return repository.salvar(colaborador);
    }

    @Override
    public void remover(UUID id) {
        buscarPorId(id);
        repository.remover(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Colaborador buscarPorId(UUID id) {
        return repository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador", id));
    }

    @Override
    @Transactional(readOnly = true)
    public Pagina<Colaborador> listar(String busca, int pagina, int tamanho) {
        int tamanhoValido = Math.clamp(tamanho, 1, TAMANHO_MAXIMO_PAGINA);
        return repository.listar(busca == null ? "" : busca.trim(), Math.max(pagina, 0), tamanhoValido);
    }

    private void garantirEmailLivre(String email) {
        if (repository.existePorEmail(email)) {
            throw new ConflitoException("Já existe colaborador com o e-mail " + email);
        }
    }
}
