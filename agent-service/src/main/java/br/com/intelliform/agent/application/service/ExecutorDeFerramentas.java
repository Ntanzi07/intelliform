package br.com.intelliform.agent.application.service;

import br.com.intelliform.agent.application.port.out.CorePort;
import br.com.intelliform.agent.application.port.out.CorePort.ColaboradorResumo;
import br.com.intelliform.agent.application.port.out.Repositorios.AcompanhamentoRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.AuditoriaRepository;
import br.com.intelliform.agent.application.port.out.Repositorios.PropostaRepository;
import br.com.intelliform.agent.domain.Mascaramento;
import br.com.intelliform.agent.domain.PoliticaDeFerramentas;
import br.com.intelliform.agent.domain.PropostaDeAcao;
import br.com.intelliform.agent.domain.RegistroDeAuditoria;
import br.com.intelliform.agent.domain.ServicoExternoException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.CONSULTAR_COLABORADOR;
import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.CONSULTAR_TREINAMENTOS;
import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.LISTAR_ACOMPANHAMENTOS;
import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.LISTAR_CURSOS;
import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.PROPOR_ACOMPANHAMENTO;
import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.PROPOR_RETREINO;
import static br.com.intelliform.agent.domain.PoliticaDeFerramentas.RECOMENDAR_CURSOS;

/**
 * O que cada ferramenta do agente faz de verdade (RF04), com as proteções do RNF03:
 * autorização pelo papel, auditoria de toda tentativa e dados pessoais mascarados.
 *
 * <p>Tudo devolve texto curto para o LLM; nada lança exceção para ele. Colaboradores são
 * identificados pelo NOME (o modelo inventava IDs nos testes), e o ID é resolvido aqui.
 */
@Service
public class ExecutorDeFerramentas {

    static final String NEGADO = "ACESSO NEGADO: o perfil do usuário não permite usar a ferramenta ";

    private final CorePort core;
    private final PropostaRepository propostas;
    private final AcompanhamentoRepository acompanhamentos;
    private final AuditoriaRepository auditoria;
    private final Clock relogio;

    public ExecutorDeFerramentas(CorePort core, PropostaRepository propostas, AcompanhamentoRepository acompanhamentos,
                                 AuditoriaRepository auditoria, Clock relogio) {
        this.core = core;
        this.propostas = propostas;
        this.acompanhamentos = acompanhamentos;
        this.auditoria = auditoria;
        this.relogio = relogio;
    }

    public String listarCursos(ContextoDaConversa ctx, String area) {
        return executar(ctx, LISTAR_CURSOS, "area=" + area, () -> {
            var cursos = core.cursos(area);
            if (cursos.isEmpty()) {
                return "Nenhum curso encontrado" + (vazio(area) ? "." : " na área " + area + ".");
            }
            // Deixa explícito que é o catálogo geral: nos testes o modelo atribuía a lista a uma pessoa.
            return "CATÁLOGO GERAL da empresa (não tem relação com nenhum colaborador específico):\n"
                    + cursos.stream()
                    .map(c -> "- %s (%s, %s, %d h)".formatted(c.titulo(), c.area(), c.nivel(), c.cargaHoras()))
                    .collect(Collectors.joining("\n"));
        });
    }

    public String consultarColaborador(ContextoDaConversa ctx, String nome) {
        return executar(ctx, CONSULTAR_COLABORADOR, "nome=" + nome, () -> comColaborador(nome, c -> {
            String nivel = core.ultimoNivel(c.id()).orElse("ainda não avaliado");
            return "Colaborador: %s | cargo: %s | departamento: %s | experiência: %d anos | e-mail: %s | último nível avaliado: %s"
                    .formatted(c.nome(), c.cargo(), c.departamento(), c.anosExperiencia(),
                            Mascaramento.email(c.email()), nivel);
        }));
    }

    public String recomendarCursos(ContextoDaConversa ctx, String nome) {
        return executar(ctx, RECOMENDAR_CURSOS, "nome=" + nome, () -> comColaborador(nome, c -> {
            var r = core.recomendacoes(c.id());
            String itens = r.itens().stream().map(i -> "- " + i.titulo() + ": " + i.justificativa())
                    .collect(Collectors.joining("\n"));
            String origem = "IA_RAG".equals(r.origem()) ? "documentos institucionais (RAG)" : "regra básica (IA indisponível)";
            return "Recomendações para %s (nível %s em %s, fonte: %s):%n%s".formatted(c.nome(), r.nivel(), r.area(),
                    origem, itens.isEmpty() ? "nenhum curso" : itens);
        }));
    }

    public String listarAcompanhamentos(ContextoDaConversa ctx, String nome) {
        return executar(ctx, LISTAR_ACOMPANHAMENTOS, "nome=" + nome, () -> {
            var lista = acompanhamentos.listar(vazio(nome) ? null : nome, 10);
            if (lista.isEmpty()) {
                return "Nenhum acompanhamento agendado" + (vazio(nome) ? "." : " para " + nome + ".");
            }
            return lista.stream().map(a -> "- %s em %s: %s".formatted(a.colaboradorNome(), a.data(), a.objetivo()))
                    .collect(Collectors.joining("\n"));
        });
    }

    public String proporAcompanhamento(ContextoDaConversa ctx, String nome, String data, String objetivo) {
        return executar(ctx, PROPOR_ACOMPANHAMENTO, "nome=%s, data=%s, objetivo=%s".formatted(nome, data, objetivo),
                () -> comColaborador(nome, c -> {
                    LocalDate dia;
                    try {
                        dia = LocalDate.parse(data);
                    } catch (DateTimeParseException | NullPointerException e) {
                        return "Data inválida: use o formato AAAA-MM-DD.";
                    }
                    if (dia.isBefore(LocalDate.now(relogio))) {
                        return "A data " + dia + " já passou. Peça uma data futura ao usuário.";
                    }
                    if (vazio(objetivo)) {
                        return "Informe o objetivo do acompanhamento.";
                    }
                    var proposta = PropostaDeAcao.nova(PropostaDeAcao.Tipo.AGENDAR_ACOMPANHAMENTO,
                            "Agendar acompanhamento com %s em %s: %s".formatted(c.nome(), dia, objetivo),
                            Map.of("colaboradorId", c.id().toString(), "colaboradorNome", c.nome(),
                                    "data", dia.toString(), "objetivo", objetivo),
                            ctx.usuario());
                    return registrarProposta(ctx, proposta);
                }));
    }

    public String consultarTreinamentos(ContextoDaConversa ctx) {
        return executar(ctx, CONSULTAR_TREINAMENTOS, "", () -> {
            var lista = core.treinamentos();
            if (lista.isEmpty()) {
                return "Nenhum treinamento de modelo solicitado.";
            }
            return lista.stream().limit(5).map(t -> "- %s: %s (%d%%)%s".formatted(t.descricao(), t.status(),
                            t.progresso(), t.acuracia() == null ? "" : ", acurácia " + Math.round(t.acuracia() * 100) + "%"))
                    .collect(Collectors.joining("\n"));
        });
    }

    public String proporRetreino(ContextoDaConversa ctx, String descricao, Integer amostras) {
        return executar(ctx, PROPOR_RETREINO, "descricao=%s, amostras=%s".formatted(descricao, amostras), () -> {
            int quantidade = amostras == null ? 3000 : amostras;
            if (quantidade < 500 || quantidade > 50000) {
                return "A quantidade de amostras deve estar entre 500 e 50000.";
            }
            String texto = vazio(descricao) ? "Retreino solicitado pelo agente" : descricao;
            var proposta = PropostaDeAcao.nova(PropostaDeAcao.Tipo.SOLICITAR_RETREINO_MODELO,
                    "Solicitar retreino do modelo de competência com %d amostras: %s".formatted(quantidade, texto),
                    Map.of("descricao", texto, "quantidadeAmostras", String.valueOf(quantidade)), ctx.usuario());
            return registrarProposta(ctx, proposta);
        });
    }

    // ---------------------------------------------------------------- apoio

    /** Autoriza, audita e executa. A negativa também é registrada (RNF03). */
    private String executar(ContextoDaConversa ctx, String ferramenta, String argumentos, Supplier<String> acao) {
        boolean permitido = PoliticaDeFerramentas.permite(ctx.usuario().papel(), ferramenta);
        auditoria.registrar(RegistroDeAuditoria.de(ctx.usuario(), ferramenta, argumentos, permitido));
        ctx.registrarUso(ferramenta, argumentos, permitido);
        if (!permitido) {
            return NEGADO + ferramenta + ".";
        }
        try {
            return acao.get();
        } catch (ServicoExternoException e) {
            return "Não foi possível consultar o sistema agora: " + e.getMessage();
        }
    }

    private String comColaborador(String nome, java.util.function.Function<ColaboradorResumo, String> acao) {
        if (vazio(nome)) {
            return "Informe o nome do colaborador.";
        }
        List<ColaboradorResumo> encontrados = core.buscarColaboradores(nome.trim());
        if (encontrados.isEmpty()) {
            return "Nenhum colaborador encontrado com o nome \"" + nome + "\".";
        }
        if (encontrados.size() > 1) {
            var exato = encontrados.stream().filter(c -> c.nome().equalsIgnoreCase(nome.trim())).findFirst();
            if (exato.isPresent()) {
                return acao.apply(exato.get());
            }
            return "Mais de um colaborador encontrado: " + encontrados.stream().map(ColaboradorResumo::nome)
                    .collect(Collectors.joining(", ")) + ". Pergunte ao usuário qual deles.";
        }
        return acao.apply(encontrados.getFirst());
    }

    private String registrarProposta(ContextoDaConversa ctx, PropostaDeAcao proposta) {
        propostas.salvar(proposta);
        ctx.registrarProposta(proposta);
        return "PROPOSTA CRIADA e aguardando aprovação do usuário na tela (nada foi executado ainda): "
                + proposta.getResumo();
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
