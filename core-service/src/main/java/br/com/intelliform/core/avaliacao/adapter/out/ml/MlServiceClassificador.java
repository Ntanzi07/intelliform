package br.com.intelliform.core.avaliacao.adapter.out.ml;

import br.com.intelliform.core.avaliacao.application.port.out.ClassificadorDeCompetencia;
import br.com.intelliform.core.avaliacao.domain.ClassificadorIndisponivelException;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.avaliacao.domain.ResultadoClassificacao;
import br.com.intelliform.core.curso.domain.Nivel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** Adapter de saída: chamada REST síncrona ao ml-service (POST /classify). */
@Component
public class MlServiceClassificador implements ClassificadorDeCompetencia {

    private final RestClient restClient;

    public MlServiceClassificador(@Qualifier("mlRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public ResultadoClassificacao classificar(RespostasAvaliacao respostas) {
        try {
            ClassifyResponse resposta = restClient.post()
                    .uri("/classify")
                    .body(new ClassifyRequest(respostas.area(), respostas.anosExperiencia(), respostas.notaTeorica(),
                            respostas.notaPratica(), respostas.cursosConcluidos(), respostas.autoavaliacao()))
                    .retrieve()
                    .body(ClassifyResponse.class);
            if (resposta == null) {
                throw new ClassificadorIndisponivelException("Resposta vazia do serviço de ML", null);
            }
            return new ResultadoClassificacao(Nivel.valueOf(resposta.nivel()), resposta.confianca(),
                    resposta.probabilidades(), resposta.modeloVersao());
        } catch (RestClientException e) {
            throw new ClassificadorIndisponivelException("Serviço de classificação indisponível no momento", e);
        }
    }

    record ClassifyRequest(String area, int anosExperiencia, double notaTeorica, double notaPratica,
                           int cursosConcluidos, int autoavaliacao) {
    }

    record ClassifyResponse(String nivel, double confianca, Map<String, Double> probabilidades,
                            String modeloVersao) {
    }
}
