package br.com.intelliform.agent.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port de saída: o que os agentes podem consultar ou pedir ao core-service. As respostas já vêm
 * resumidas em records simples; o adapter REST cuida do JSON.
 */
public interface CorePort {

    List<ColaboradorResumo> buscarColaboradores(String nome);

    Optional<String> ultimoNivel(UUID colaboradorId);

    RecomendacaoResumo recomendacoes(UUID colaboradorId);

    List<CursoResumo> cursos(String area);

    List<TreinamentoResumo> treinamentos();

    UUID solicitarTreinamento(String descricao, int quantidadeAmostras, String solicitadoPor);

    record ColaboradorResumo(UUID id, String nome, String email, String cargo, String departamento,
                             int anosExperiencia) {
    }

    record CursoResumo(String titulo, String area, String nivel, int cargaHoras) {
    }

    record RecomendacaoResumo(String origem, String nivel, String area, List<ItemRecomendado> itens) {
        public record ItemRecomendado(String titulo, String justificativa) {
        }
    }

    record TreinamentoResumo(String descricao, String status, int progresso, String modeloVersao, Double acuracia) {
    }
}
