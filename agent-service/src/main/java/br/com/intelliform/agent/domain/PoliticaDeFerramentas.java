package br.com.intelliform.agent.domain;

import br.com.intelliform.agent.domain.UsuarioAutenticado.Papel;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RNF03 — controle de acesso dos agentes às ferramentas.
 *
 * <p>Duas barreiras: (1) o LLM só "enxerga" as ferramentas permitidas para o papel do usuário;
 * (2) cada ferramenta confere de novo antes de executar (defesa em profundidade), e toda
 * tentativa é auditada.
 */
public final class PoliticaDeFerramentas {

    public static final String LISTAR_CURSOS = "listarCatalogoDeCursos";
    public static final String CONSULTAR_COLABORADOR = "consultarColaborador";
    public static final String RECOMENDAR_CURSOS = "recomendarCursos";
    public static final String LISTAR_ACOMPANHAMENTOS = "listarAcompanhamentos";
    public static final String PROPOR_ACOMPANHAMENTO = "proporAcompanhamento";
    public static final String CONSULTAR_TREINAMENTOS = "consultarTreinamentosDeModelo";
    public static final String PROPOR_RETREINO = "proporRetreinoDoModelo";

    private static final Set<Papel> TODOS = Set.of(Papel.values());
    private static final Set<Papel> GESTAO = Set.of(Papel.ADMIN, Papel.GESTOR);
    private static final Set<Papel> ADMIN = Set.of(Papel.ADMIN);

    private static final Map<String, Set<Papel>> PERMISSOES = Map.of(
            LISTAR_CURSOS, TODOS,                 // catálogo não tem dado pessoal
            CONSULTAR_COLABORADOR, GESTAO,        // dados pessoais
            RECOMENDAR_CURSOS, GESTAO,
            LISTAR_ACOMPANHAMENTOS, GESTAO,
            PROPOR_ACOMPANHAMENTO, GESTAO,        // escrita: vira proposta
            CONSULTAR_TREINAMENTOS, ADMIN,        // operação de IA
            PROPOR_RETREINO, ADMIN);              // escrita: vira proposta

    private PoliticaDeFerramentas() {
    }

    public static boolean permite(Papel papel, String ferramenta) {
        return PERMISSOES.getOrDefault(ferramenta, Set.of()).contains(papel);
    }

    public static Set<String> permitidasPara(Papel papel) {
        return PERMISSOES.entrySet().stream()
                .filter(e -> e.getValue().contains(papel))
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }
}
