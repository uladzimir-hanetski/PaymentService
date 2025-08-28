package org.example.paymentservice.service;

import org.example.paymentservice.exception.GeneratorServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;
import java.util.List;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeneratorServiceTest {
    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestHeadersUriSpec requestSpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    @InjectMocks
    private GeneratorService generatorService;

    @BeforeEach
    void initialize() {
        ReflectionTestUtils.setField(generatorService, "uri", "https://uri.com");
    }

    @Test
    void generateIntegers() {
        List<Integer> response = List.of(2);

        when(restClient.get()).thenReturn(requestSpec);
        when(requestSpec.uri(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.body(any(ParameterizedTypeReference.class))).thenReturn(response);

        List<Integer> result = generatorService.generateIntegers();

        assertThat(result.size()).isEqualTo(1);
    }

    @Test
    void generateIntegersGeneratorServiceUnavailable() {
        when(restClient.get()).thenReturn(requestSpec);
        when(requestSpec.uri(any(String.class))).thenReturn(requestSpec);
        when(requestSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any()))
                .thenThrow(new GeneratorServiceException("Generator service unavailable"));

        assertThrows(GeneratorServiceException.class, () -> generatorService.generateIntegers());
    }
}
