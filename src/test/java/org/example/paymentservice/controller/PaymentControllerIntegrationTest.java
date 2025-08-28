package org.example.paymentservice.controller;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.example.paymentservice.dto.PaymentRequest;
import org.example.paymentservice.dto.PaymentResponse;
import org.example.paymentservice.entity.Payment;
import org.example.paymentservice.entity.PaymentStatus;
import org.example.paymentservice.exception.ErrorResponse;
import org.example.paymentservice.mapper.PaymentMapper;
import org.example.paymentservice.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentControllerIntegrationTest {
    private static final String BASE_URL = "/api/v1/payments";
    private static final String ORDER_URL = "/order_id/";
    private static final String USER_URL = "/user_id/";
    private static final String SUM_URL = "/total_sum";

    @Container
    static MongoDBContainer mongoDB = new MongoDBContainer("mongodb/mongodb-community-server:8.0.12-ubi9")
            .withExposedPorts(27017);

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.0.0");

    @DynamicPropertySource
    static void containersProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDB::getReplicaSetUrl);
        registry.add("KAFKA_URI", kafka::getBootstrapServers);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("GEN_SERVICE_URI", () -> "http://localhost:" + wireMock.port() + "/generate");
    }

    @BeforeAll
    static void startServer() {
        wireMock = new WireMockServer(0);
        wireMock.start();
        WireMock.configureFor("localhost", wireMock.port());
    }

    private static WireMockServer wireMock;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private PaymentMapper paymentMapper;

    private final PaymentRequest paymentRequest = new PaymentRequest();
    private Payment payment;
    private final String userId = UUID.randomUUID().toString();
    private final String orderId = UUID.randomUUID().toString();
    private final String paymentId = UUID.randomUUID().toString();

    @BeforeEach
    void initialize() {
        paymentRequest.setUserId(userId);
        paymentRequest.setStatus(PaymentStatus.CREATED);
        paymentRequest.setPaymentAmount(BigDecimal.valueOf(200));
        paymentRequest.setOrderId(orderId);

        payment = paymentMapper.toEntity(paymentRequest);
        payment.setId(paymentId);
        payment.setTimestamp(Instant.now());

        paymentRepository.deleteAll();
    }

    void processPayment(int num) {
        wireMock.stubFor(get(urlPathEqualTo("/generate"))
                .willReturn(aResponse()
                        .withBody(List.of(num).toString())
                        .withHeader("Content-Type", "application/json")
                        .withStatus(HttpStatus.OK.value())));
    }

    @Test
    void createPayment() {
        ResponseEntity<PaymentResponse> response = restTemplate.postForEntity(BASE_URL, paymentRequest, PaymentResponse.class);

        assertThat(response.getBody().getId()).isNotNull();
    }

    @Test
    void findPaymentByOrderId() {
        paymentRepository.save(payment);

        ResponseEntity<PaymentResponse> response = restTemplate.getForEntity(BASE_URL + ORDER_URL + payment.getOrderId(), PaymentResponse.class);

        assertThat(response.getBody().getId()).isEqualTo(payment.getId());
    }

    @Test
    void findPaymentByOrderIdPaymentNotFound() {
        ResponseEntity<ErrorResponse> response = restTemplate.getForEntity(BASE_URL + ORDER_URL + UUID.randomUUID(), ErrorResponse.class);

        assertThat(response.getBody().getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
    }

    @Test
    void findPaymentsByUserId() {
        paymentRepository.save(payment);

        ResponseEntity<RestPage<PaymentResponse>> response = restTemplate.exchange(
                BASE_URL + USER_URL + userId, HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {});

        assertThat(response.getBody().getContent().getFirst().getId()).isEqualTo(paymentId);
    }

    @Test
    void findPaymentsByUserIdEmpty() {
        ResponseEntity<RestPage<PaymentResponse>> response = restTemplate.exchange(
                BASE_URL + USER_URL + UUID.randomUUID(), HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {});

        assertThat(response.getBody().getContent().size()).isZero();
    }

    @Test
    void findPaymentsByStatuses() {
        paymentRepository.save(payment);

        ResponseEntity<RestPage<PaymentResponse>> response = restTemplate.exchange(
                BASE_URL + "/statuses?statuses=CREATED", HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {});

        assertThat(response.getBody().getContent().getFirst().getId()).isEqualTo(paymentId);
    }

    @Test
    void findTotalSumForPeriod() {
        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.save(payment);

        ResponseEntity<BigDecimal> response = restTemplate.getForEntity(BASE_URL + SUM_URL
                + "?start=2000-01-01&end=2025-10-10", BigDecimal.class);

        assertThat(response.getBody()).isEqualTo(payment.getPaymentAmount());
    }

    @Test
    void findTotalSumForPeriodIllegalArgument() {
        ResponseEntity<ErrorResponse> response = restTemplate.getForEntity(BASE_URL + SUM_URL
                + "?start=2025-10-10&end=2000-01-01", ErrorResponse.class);

        assertThat(response.getBody().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
    }

    @Test
    void payPaymentSuccess() {
        paymentRepository.save(payment);
        processPayment(2);

        ResponseEntity<PaymentResponse> response = restTemplate.postForEntity(BASE_URL + "/"
                + paymentId + "/pay", null, PaymentResponse.class);

        assertThat(response.getBody().getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void payPaymentFailed() {
        paymentRepository.save(payment);
        processPayment(1);

        ResponseEntity<PaymentResponse> response = restTemplate.postForEntity(BASE_URL + "/"
                + paymentId + "/pay", null, PaymentResponse.class);

        assertThat(response.getBody().getStatus()).isEqualTo(PaymentStatus.FAILED);
    }

    @Test
    void payPaymentPaymentNotFound() {
        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(BASE_URL + "/"
                + UUID.randomUUID() + "/pay", null, ErrorResponse.class);

        assertThat(response.getBody().getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
    }

    @Test
    void payPaymentIllegalState() {
        payment.setStatus(PaymentStatus.PROCESSING);
        paymentRepository.save(payment);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(BASE_URL + "/"
                + paymentId + "/pay", null, ErrorResponse.class);

        assertThat(response.getBody().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
    }

    static class RestPage<T> extends PageImpl<T> {
        @JsonCreator(mode = JsonCreator.Mode.PROPERTIES)
        public RestPage(@JsonProperty("content") List<T> content, @JsonProperty("number") int number,
                        @JsonProperty("size") int size, @JsonProperty("totalElements") Long totalElements,
                        @JsonProperty("pageable") JsonNode pageable, @JsonProperty("last") boolean last,
                        @JsonProperty("totalPages") int totalPages, @JsonProperty("sort") JsonNode sort,
                        @JsonProperty("first") boolean first, @JsonProperty("numberOfElements") int numberOfElements) {
            super(content, PageRequest.of(number, size), totalElements);
        }

        public RestPage(List<T> content, Pageable pageable, long total) {
            super(content, pageable, total);
        }

        public RestPage(List<T> content) {
            super(content);
        }

        public RestPage() {
            super(new ArrayList<>());
        }
    }
}
