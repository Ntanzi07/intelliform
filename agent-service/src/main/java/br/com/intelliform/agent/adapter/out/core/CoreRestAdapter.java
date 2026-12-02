package br.com.intelliform.agent.adapter.out.core;

import br.com.intelliform.agent.application.port.out.CorePort;
import br.com.intelliform.agent.domain.ServicoExternoException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Adapter de saída: chamadas REST ao core-service pela rede interna do Docker (não passa pelo
 * gateway; o core não é exposto para fora). Só os campos que os agentes precisam são lidos.
 */
@Component
class CoreRestAdapter implements CorePort {

    private final RestClient core;

    CoreRestAdapter(@Qualifier("coreRestClient") RestClient core) {
        this.core = core;
    }

    @Override
    public List<ColaboradorResumo> buscarColaboradores(String nome) {
        return chamar(() -> core.get().uri(u -> u.path("/colaboradores").queryParam("busca", nome)
                .queryParam("tamanho", 5).build()).retrieve().body(PaginaColaboradores.class).itens());
    }

    @Override
    public Optional<String> ultimoNivel(UUID colaboradorId) {
        List<Map<String, Object>> historico = chamar(() -> core.get().uri("/colaboradores/{id}/avaliacoes", colaboradorId)
                .retrieve().body(new ParameterizedTypeReference<>() {
                }));
        return historico == null || historico.isEmpty() ? Optional.empty()
                : Optional.of(String.valueOf(historico.getFirst().get("nivel")));
    }

    @Override
    public RecomendacaoResumo recomendacoes(UUID colaboradorId) {
        RecomendacaoDto r = chamar(() -> core.get().uri("/colaboradores/{id}/recomendacoes", colaboradorId)
                .retrieve().body(RecomendacaoDto.class));
        return new RecomendacaoResumo(r.origem(), r.nivelConsiderado(), r.areaConsiderada(),
                r.itens().stream().map(i -> new RecomendacaoResumo.ItemRecomendado(i.titulo(), i.justificativa())).toList());
    }

    @Override
    public List<CursoResumo> cursos(String area) {
        return chamar(() -> core.get().uri(u -> {
            var b = u.path("/cursos").queryParam("tamanho", 50);
            if (area != null && !area.isBlank()) {
                b.queryParam("area", area);
            }
            return b.build();
        }).retrieve().body(PaginaCursos.class).itens());
    }

    @Override
    public List<TreinamentoResumo> treinamentos() {
        return chamar(() -> core.get().uri("/treinamentos").retrieve()
                .body(new ParameterizedTypeReference<List<TreinamentoResumo>>() {
                }));
    }

    @Override
    public UUID solicitarTreinamento(String descricao, int quantidadeAmostras, String solicitadoPor) {
        Map<String, Object> criado = chamar(() -> core.post().uri("/treinamentos")
                .body(Map.of("descricao", descricao, "quantidadeAmostras", quantidadeAmostras,
                        "solicitadoPor", solicitadoPor + " (via agente)"))
                .retrieve().body(new ParameterizedTypeReference<>() {
                }));
        return UUID.fromString(String.valueOf(criado.get("id")));
    }

    private static <T> T chamar(Supplier<T> chamada) {
        try {
            return chamada.get();
        } catch (RestClientException e) {
            throw new ServicoExternoException("core-service indisponível", e);
        }
    }

    record PaginaColaboradores(List<ColaboradorResumo> itens) {
    }

    record PaginaCursos(List<CursoResumo> itens) {
    }

    record ItemDto(String titulo, String justificativa) {
    }

    record RecomendacaoDto(String origem, String nivelConsiderado, String areaConsiderada, List<ItemDto> itens) {
    }
}
