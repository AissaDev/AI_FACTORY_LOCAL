package io.aifactorylocal.api.data;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(AiEngineProperties.class)
public class DataPreparationConfiguration {

    @Bean("aiEngineRestClient")
    RestClient aiEngineRestClient(RestClient.Builder builder, AiEngineProperties properties) {
        return createClient(builder, properties, Duration.ofMinutes(3));
    }

    @Bean("aiEngineEvaluationRestClient")
    RestClient aiEngineEvaluationRestClient(RestClient.Builder builder, AiEngineProperties properties) {
        return createClient(builder, properties, Duration.ofMinutes(11));
    }

    private RestClient createClient(
            RestClient.Builder builder,
            AiEngineProperties properties,
            Duration readTimeout
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(readTimeout);

        return builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }
}
