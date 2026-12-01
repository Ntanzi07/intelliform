package br.com.intelliform.core.recomendacao.application.service;

import br.com.intelliform.core.avaliacao.application.port.in.AvaliarCompetenciaUseCase;
import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.colaborador.application.port.in.ConsultarColaboradorUseCase;
import br.com.intelliform.core.colaborador.domain.Colaborador;
import br.com.intelliform.core.curso.application.port.in.ConsultarCursoUseCase;
import br.com.intelliform.core.curso.application.port.in.FiltroCurso;
import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.curso.domain.Nivel;
import br.com.intelliform.core.recomendacao.application.port.in.RecomendarCursosUseCase;
import br.com.intelliform.core.recomendacao.application.port.out.MotorDeRecomendacao;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.MotorIndisponivelException;
import br.com.intelliform.core.recomendacao.domain.PerfilRecomendacao;
import br.com.intelliform.core.recomendacao.domain.Recomendacao;
import br.com.intelliform.core.recomendacao.domain.Recomendacao.Origem;
import br.com.intelliform.core.recomendacao.domain.RegraBasicaDeRecomendacao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * RF03 + RNF04.
 *
 * <p>Junta o que o core sabe (cadastro, última avaliação, catálogo) e pede a recomendação à IA.
 * Se a IA falhar, responde com a regra básica: o usuário recebe algo útil e o resto da plataforma
 * nem percebe. É assim que a IA pode evoluir, cair ou ser trocada sem comprometer o negócio.
 */
@Service
public class RecomendacaoService implements RecomendarCursosUseCase {

    private static final Logger log = LoggerFactory.getLogger(RecomendacaoService.class);
    static final int LIMITE = 3;
    static final String AVISO_SEM_IA =
            "O serviço de IA está indisponível no momento. Mostrando uma recomendação básica pelas regras da política.";

    private static final Map<String, String> AREA_POR_DEPARTAMENTO = Map.of(
            "tecnologia", "Programação",
            "dados", "Dados",
            "pessoas", "Liderança",
            "pmo", "Liderança");

    private final ConsultarColaboradorUseCase colaboradores;
    private final AvaliarCompetenciaUseCase avaliacoes;
    private final ConsultarCursoUseCase cursos;
    private final MotorDeRecomendacao motor;

    public RecomendacaoService(ConsultarColaboradorUseCase colaboradores, AvaliarCompetenciaUseCase avaliacoes,
                               ConsultarCursoUseCase cursos, MotorDeRecomendacao motor) {
        this.colaboradores = colaboradores;
        this.avaliacoes = avaliacoes;
        this.cursos = cursos;
        this.motor = motor;
    }

    @Override
    public Recomendacao recomendar(UUID colaboradorId) {
        Colaborador colaborador = colaboradores.buscarPorId(colaboradorId);
        PerfilRecomendacao perfil = montarPerfil(colaborador);
        List<Curso> catalogo = cursos.listar(new FiltroCurso(null, null, null), 0, 100).itens();

        try {
            List<CursoRecomendado> itens = motor.recomendar(perfil, catalogo, LIMITE);
            return new Recomendacao(perfil.nivel(), perfil.area(), Origem.IA_RAG, null, itens);
        } catch (MotorIndisponivelException e) {
            log.warn("IA indisponível, usando regra básica: {}", e.getMessage());
            return new Recomendacao(perfil.nivel(), perfil.area(), Origem.REGRA_BASICA, AVISO_SEM_IA,
                    RegraBasicaDeRecomendacao.recomendar(perfil, catalogo, LIMITE));
        }
    }

    @Override
    public Map<String, Object> estadoDaIa() {
        return motor.estado();
    }

    /** Usa a última avaliação de competência (RF02). Sem avaliação, considera nível básico. */
    private PerfilRecomendacao montarPerfil(Colaborador c) {
        List<Avaliacao> historico = avaliacoes.historico(c.getId());
        Avaliacao ultima = historico.isEmpty() ? null : historico.getFirst();
        Nivel nivel = ultima == null ? Nivel.BASICO : ultima.nivel();
        String area = ultima != null ? ultima.respostas().area()
                : AREA_POR_DEPARTAMENTO.getOrDefault(c.getDepartamento().toLowerCase(), "Outra");
        return new PerfilRecomendacao(c.getCargo(), c.getDepartamento(), c.getAnosExperiencia(), nivel, area);
    }
}
