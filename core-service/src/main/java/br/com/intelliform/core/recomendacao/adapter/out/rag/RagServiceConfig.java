package br.com.intelliform.core.recomendacao.adapter.out.rag;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class RagServiceConfig {

    @Bean
    RestClient ragRestClient(RestClient.Builder builder, @Value("${intelliform.services.rag-url}") String url,
                             @Value("${intelliform.recomendacao.timeout-ia}") Duration timeout) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1) // uvicorn não aceita upgrade h2c
                .connectTimeout(Duration.ofSeconds(1))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        return builder.baseUrl(url).requestFactory(factory).build();
    }

    /**
     * Circuit breaker (RNF04). Janela das últimas 4 chamadas: se metade falhar, o circuito ABRE e,
     * por 30 s, o core nem tenta chamar a IA — responde na hora com a regra básica, sem prender
     * threads esperando timeout. Depois deixa 1 chamada de teste passar (MEIO_ABERTO) e, se der
     * certo, FECHA de novo.
     */
    @Bean
    CircuitBreaker ragCircuitBreaker(@Value("${intelliform.recomendacao.circuito-aberto-por}") Duration abertoPor) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(4)
                .minimumNumberOfCalls(2)
                .failureRateThreshold(50)
                .waitDurationInOpenState(abertoPor)
                .permittedNumberOfCallsInHalfOpenState(1)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .build();
        return CircuitBreaker.of("rag-service", config);
    }
}
