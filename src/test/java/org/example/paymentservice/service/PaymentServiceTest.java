package org.example.paymentservice.service;

import org.example.paymentservice.dto.PaymentRequest;
import org.example.paymentservice.dto.PaymentResponse;
import org.example.paymentservice.entity.Payment;
import org.example.paymentservice.entity.PaymentMessage;
import org.example.paymentservice.entity.PaymentStatus;
import org.example.paymentservice.entity.PaymentSum;
import org.example.paymentservice.exception.PaymentNotFoundException;
import org.example.paymentservice.kafka.PaymentProducer;
import org.example.paymentservice.mapper.PaymentMapper;
import org.example.paymentservice.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private GeneratorService generatorService;

    @Mock
    private PaymentProducer paymentProducer;

    @InjectMocks
    private PaymentService paymentService;

    private final PaymentRequest paymentRequest = new PaymentRequest();
    private final Payment payment = new Payment();
    private final PaymentMessage paymentMessage = new PaymentMessage();
    private final PaymentResponse paymentResponse = new PaymentResponse();
    private final String orderId = UUID.randomUUID().toString();
    private final String userId = UUID.randomUUID().toString();
    private final Pageable pageable = Pageable.ofSize(5);
    private final PaymentSum paymentSum = new PaymentSum();

    @BeforeEach
    void initialize() {
        paymentRequest.setPaymentAmount(BigDecimal.valueOf(200));
        paymentRequest.setStatus(PaymentStatus.CREATED);
        paymentRequest.setOrderId(orderId);
        paymentRequest.setUserId(userId);

        payment.setPaymentAmount(BigDecimal.valueOf(200));
        payment.setOrderId(orderId);
        payment.setUserId(userId);
        payment.setStatus(PaymentStatus.CREATED);

        paymentMessage.setOrderId(orderId);
        paymentMessage.setPaymentId(UUID.randomUUID().toString());
        paymentMessage.setPaymentStatus(PaymentStatus.CREATED.name());

        paymentResponse.setOrderId(orderId);
        paymentResponse.setUserId(userId);

        paymentSum.setTotal(BigDecimal.valueOf(200));
    }

    private Payment successPayment() {
        Payment successPayment = new Payment();
        successPayment.setPaymentAmount(BigDecimal.valueOf(200));
        successPayment.setStatus(PaymentStatus.SUCCESS);
        successPayment.setOrderId(orderId);
        successPayment.setUserId(userId);

        return successPayment;
    }

    private Payment failedPayment() {
        Payment failedPayment = new Payment();
        failedPayment.setPaymentAmount(BigDecimal.valueOf(200));
        failedPayment.setStatus(PaymentStatus.FAILED);
        failedPayment.setOrderId(orderId);
        failedPayment.setUserId(userId);

        return failedPayment;
    }

    @Test
    void createPayment() {
        when(paymentMapper.toEntity(paymentRequest)).thenReturn(payment);
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(paymentMapper.toMessage(payment)).thenReturn(paymentMessage);
        when(paymentMapper.toResponse(payment)).thenReturn(paymentResponse);

        PaymentResponse response = paymentService.createPayment(paymentRequest);

        assertThat(response.getOrderId()).isEqualTo(paymentResponse.getOrderId());
        assertThat(response.getUserId()).isEqualTo(paymentResponse.getUserId());
    }

    @Test
    void findPaymentByOrderId() {
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.of(payment));
        when(paymentMapper.toResponse(payment)).thenReturn(paymentResponse);

        PaymentResponse response = paymentService.findPaymentByOrderId(orderId);

        assertThat(response.getOrderId()).isEqualTo(orderId);
    }

    @Test
    void findPaymentByOrderIdPaymentNotFound() {
        when(paymentRepository.findByOrderId(orderId)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.findPaymentByOrderId(orderId));
    }

    @Test
    void findPaymentsByUserId() {
        Page<Payment> page = new PageImpl<>(List.of(payment));

        when(paymentRepository.findAllByUserId(userId, pageable)).thenReturn(page);
        when(paymentMapper.toResponse(payment)).thenReturn(paymentResponse);

        Page<PaymentResponse> response = paymentService.findPaymentsByUserId(userId, pageable);

        assertThat(response.getTotalElements()).isEqualTo(1);
    }

    @Test
    void findPaymentsByStatuses() {
        Page<Payment> page = new PageImpl<>(List.of(payment));

        when(paymentRepository.findAllByStatusIn(List.of(PaymentStatus.CREATED), pageable)).thenReturn(page);
        when(paymentMapper.toResponse(payment)).thenReturn(paymentResponse);

        Page<PaymentResponse> response = paymentService
                .findPaymentsByStatuses(List.of(PaymentStatus.CREATED), pageable);

        assertThat(response.getTotalElements()).isEqualTo(1);
    }

    @Test
    void findPaymentsByStatusesEmptyStatuses() {
        Page<PaymentResponse> response = paymentService.findPaymentsByStatuses(List.of(), pageable);

        assertThat(response).isEqualTo(Page.empty(pageable));
    }

    @Test
    void getTotalSumForPeriod() {
        when(paymentRepository.getTotalSumForPeriod(any(Instant.class), any(Instant.class),
                any())).thenReturn(Optional.of(paymentSum));

        BigDecimal sum = paymentService.getTotalSumForPeriod(
                LocalDate.now(), LocalDate.now().plusDays(1));

        assertThat(sum).isEqualTo(paymentSum.getTotal());
    }

    @Test
    void getTotalSumForPeriodEmptySum() {
        when(paymentRepository.getTotalSumForPeriod(any(), any(), any())).thenReturn(Optional.empty());

        BigDecimal sum = paymentService.getTotalSumForPeriod(
                LocalDate.now(), LocalDate.now().plusDays(1));

        assertThat(sum).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getTotalSumForPeriodIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> paymentService
                .getTotalSumForPeriod(LocalDate.now().plusDays(1), LocalDate.now()));
    }

    @Test
    void payPaymentSuccess() {
        Payment succesPayment = successPayment();
        paymentResponse.setStatus(PaymentStatus.SUCCESS);

        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));
        when(generatorService.generateIntegers()).thenReturn(List.of(2));
        when(paymentMapper.toMessage(any())).thenReturn(paymentMessage);
        when(paymentRepository.save(succesPayment)).thenReturn(succesPayment);
        when(paymentMapper.toResponse(succesPayment)).thenReturn(paymentResponse);

        PaymentResponse response = paymentService.payPayment(orderId);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(paymentProducer, times(1)).sendPaymentMessage(any());
    }

    @Test
    void payPaymentFailed() {
        Payment failedPayment = failedPayment();
        paymentResponse.setStatus(PaymentStatus.FAILED);

        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));
        when(generatorService.generateIntegers()).thenReturn(List.of(1));
        when(paymentRepository.save(failedPayment)).thenReturn(failedPayment);
        when(paymentMapper.toResponse(failedPayment)).thenReturn(paymentResponse);

        PaymentResponse response = paymentService.payPayment(orderId);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.FAILED);
        verify(paymentProducer, never()).sendPaymentMessage(any());
    }

    @Test
    void payPaymentPaymentNotFound() {
        when(paymentRepository.findById(any())).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () -> paymentService.payPayment(UUID.randomUUID().toString()));
    }

    @Test
    void payPaymentIllegalState() {
        payment.setStatus(PaymentStatus.PROCESSING);
        when(paymentRepository.findById(any())).thenReturn(Optional.of(payment));

        assertThrows(IllegalStateException.class, () -> paymentService.payPayment(UUID.randomUUID().toString()));
    }
}
