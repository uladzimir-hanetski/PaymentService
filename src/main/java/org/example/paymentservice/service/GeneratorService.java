package org.example.paymentservice.service;

import lombok.RequiredArgsConstructor;
import org.example.paymentservice.exception.GeneratorServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GeneratorService {
    @Value("${GEN_SERVICE_URI}")
    private String uri;

    private final RestClient restClient;

    public List<Integer> generateIntegers() {
        return restClient.get().uri(uri)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw new GeneratorServiceException("Generator service unavailable");
                })
                .body(new ParameterizedTypeReference<>() {});
    }
}
