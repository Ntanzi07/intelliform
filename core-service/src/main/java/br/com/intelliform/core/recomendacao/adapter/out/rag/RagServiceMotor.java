package br.com.intelliform.core.recomendacao.adapter.out.rag;

import br.com.intelliform.core.curso.domain.Curso;
import br.com.intelliform.core.recomendacao.application.port.out.MotorDeRecomendacao;
import br.com.intelliform.core.recomendacao.domain.CursoRecomendado;
import br.com.intelliform.core.recomendacao.domain.MotorIndisponivelException;
import br.com.intelliform.core.recomendacao.domain.PerfilRecomendacao;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Adapter de saída: chama o contrato /v1 do rag-service, protegido por circuit breaker. */
@Component
public class RagServiceMotor implements MotorDeRecomendacao {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;

    public RagServiceMotor(@Qualifier("ragRestClient") RestClient restClient, CircuitBreaker ragCircuitBreaker) {
        this.restClient = restClient;
        this.circuitBreaker = ragCircuitBreaker;
    }

    @Override
    public List<CursoRecomendado> recomendar(PerfilRecomendacao perfil, List<Curso> catalogo, int limite) {
        try {
            return circuitBreaker.executeSupplier(() -> chamar(perfil, catalogo, limite));
        } catch (CallNotPermittedException e) {
            throw new MotorIndisponivelException("Circuito aberto: a IA falhou recentemente", e);
        } catch (RestClientException e) {
            throw new MotorIndisponivelException("rag-service indisponível: " + e.getMessage(), e);
        }
    }

    private List<CursoRecomendado> chamar(PerfilRecomendacao perfil, List<Curso> catalogo, int limite) {
        var requisicao = new RecomendarRequest(
                new PerfilDto(perfil.cargo(), perfil.departamento(), perfil.anosExperiencia(), perfil.nivel().name(),
                        perfil.area()),
                catalogo.stream().map(c -> new CursoDto(c.getId().toString(), c.getTitulo(), c.getDescricao(),
                        c.getArea(), c.getNivel().name())).toList(),
                limite);
        RecomendarResponse resposta = restClient.post().uri("/v1/recomendar").body(requisicao).retrieve()
                .body(RecomendarResponse.class);
        if (resposta == null) {
            throw new RestClientException("Resposta vazia do rag-service");
        }
        Map<String, Curso> porId = catalogo.stream()
                .collect(Collectors.toMap(c -> c.getId().toString(), Function.identity()));
        return resposta.recomendacoes().stream()
                .filter(r -> porId.containsKey(r.cursoId())) // ignora qualquer curso que não está no catálogo
                .map(r -> new CursoRecomendado(porId.get(r.cursoId()), r.justificativa(),
                        r.fontes().stream().map(f -> new CursoRecomendado.Fonte(f.documento(), f.secao())).toList()))
                .toList();
    }

    @Override
    public Map<String, Object> estado() {
        var metricas = circuitBreaker.getMetrics();
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("circuito", circuitBreaker.getState().name());
        estado.put("chamadasNaJanela", metricas.getNumberOfBufferedCalls());
        estado.put("falhasNaJanela", metricas.getNumberOfFailedCalls());
        estado.put("chamadasBloqueadas", metricas.getNumberOfNotPermittedCalls());
        return estado;
    }

    record PerfilDto(String cargo, String departamento, int anosExperiencia, String nivel, String area) {
    }

    record CursoDto(String id, String titulo, String descricao, String area, String nivel) {
    }

    record RecomendarRequest(PerfilDto perfil, List<CursoDto> cursos, int limite) {
    }

    record FonteDto(String documento, String secao, String trecho) {
    }

    record ItemDto(String cursoId, String titulo, String justificativa, double pontuacao, List<FonteDto> fontes) {
    }

    record RecomendarResponse(List<ItemDto> recomendacoes, String geradoPor, String modelo) {
    }
}
