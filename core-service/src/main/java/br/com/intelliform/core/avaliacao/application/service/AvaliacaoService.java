package br.com.intelliform.core.avaliacao.application.service;

import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase;
import br.com.intelliform.core.avaliacao.application.port.out.AvaliacaoRepository;
import br.com.intelliform.core.avaliacao.application.port.out.ClassificadorDeCompetencia;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.avaliacao.domain.ResultadoClassificacao;
import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AvaliacaoService implements AvaliarCompetenciaUseCase {

    private final ConsultarColaboradorUseCase colaboradores;
    private final ClassificadorDeCompetencia classificador;
    private final AvaliacaoRepository repository;

    public AvaliacaoService(ConsultarColaboradorUseCase colaboradores, ClassificadorDeCompetencia classificador,
                            AvaliacaoRepository repository) {
        this.colaboradores = colaboradores;
        this.classificador = classificador;
        this.repository = repository;
    }

    /**
     * Sem @Transactional de propósito: a chamada ao ML não deve segurar uma conexão do banco
     * aberta enquanto espera a resposta. Só o save abre transação.
     */
    @Override
    public Avaliacao avaliar(UUID colaboradorId, DadosAvaliacao dados) {
        Colaborador colaborador = colaboradores.buscarPorId(colaboradorId);
        var respostas = new RespostasAvaliacao(dados.area(), colaborador.getAnosExperiencia(), dados.notaTeorica(),
                dados.notaPratica(), dados.cursosConcluidos(), dados.autoavaliacao());
        ResultadoClassificacao resultado = classificador.classificar(respostas);
        return repository.salvar(Avaliacao.nova(colaboradorId, respostas, resultado));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Avaliacao> historico(UUID colaboradorId) {
        colaboradores.buscarPorId(colaboradorId);
        return repository.listarPorColaborador(colaboradorId);
    }
}
