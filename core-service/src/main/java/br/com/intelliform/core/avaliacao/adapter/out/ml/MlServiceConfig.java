package br.com.intelliform.core.avaliacao.adapter.out.ml;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
class MlServiceConfig {

    /**
     * Timeouts curtos: o RNF01 dá 2 s para a resposta inteira. Se o ML não responder em 1,5 s,
     * é melhor devolver 503 rápido do que deixar o usuário esperando e acumular threads presas.
     */
    @Bean
    RestClient mlRestClient(RestClient.Builder builder, @Value("${intelliform.services.ml-url}") String url) {
        // HTTP/1.1 explícito: o padrão do HttpClient tenta upgrade para HTTP/2 (h2c), que o uvicorn recusa.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(500))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(1500));
        return builder.baseUrl(url).requestFactory(factory).build();
    }
}
