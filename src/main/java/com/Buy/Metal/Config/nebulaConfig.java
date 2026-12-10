package com.Buy.Metal.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class nebulaConfig {
    @Bean
    public RestClient nebulaRestClient(

        @Value("${nebula.api.base-url}") String baseUrl,
        @Value("${nebula.api.key}") String apiKey) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("x-api-key", apiKey)
                .build();
    }
}
