package org.example.paymentservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.paymentservice.dto.PaymentRequest;
import org.example.paymentservice.dto.PaymentResponse;
import org.example.paymentservice.entity.Payment;
import org.example.paymentservice.entity.PaymentStatus;
import org.example.paymentservice.entity.PaymentSum;
import org.example.paymentservice.exception.PaymentNotFoundException;
import org.example.paymentservice.kafka.PaymentProducer;
import org.example.paymentservice.mapper.PaymentMapper;
import org.example.paymentservice.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final GeneratorService generatorService;
    private final PaymentProducer paymentProducer;

    public PaymentResponse createPayment(PaymentRequest paymentRequest) {
        Payment payment = paymentMapper.toEntity(paymentRequest);
        payment.setId(UUID.randomUUID().toString());
        payment.setTimestamp(Instant.now());

        Payment savedPayment = paymentRepository.save(payment);
        log.info("Payment was created successfully with id {}.", savedPayment.getId());

        paymentProducer.sendPaymentMessage(paymentMapper.toMessage(savedPayment));

        return paymentMapper.toResponse(savedPayment);
    }

    public PaymentResponse findPaymentByOrderId(String orderId) {
        return paymentMapper.toResponse(paymentRepository.findByOrderId(orderId).orElseThrow(
                () -> new PaymentNotFoundException("Payment not found")));
    }

    public Page<PaymentResponse> findPaymentsByUserId(String userId, Pageable pageable) {
        return paymentRepository.findAllByUserId(userId, pageable)
                .map(paymentMapper::toResponse);
    }

    public Page<PaymentResponse> findPaymentsByStatuses(List<PaymentStatus> statuses,
                                                        Pageable pageable) {
        if (statuses == null || statuses.isEmpty()) {
            return Page.empty(pageable);
        }

        return paymentRepository.findAllByStatusIn(statuses, pageable)
                .map(paymentMapper::toResponse);
    }

    public BigDecimal getTotalSumForPeriod(LocalDate start, LocalDate end) {
        if (start.isAfter(end)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }

        Instant startInstant = start.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant endInstant = end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        List<PaymentStatus> statuses = List.of(PaymentStatus.SUCCESS);

        return paymentRepository.getTotalSumForPeriod(startInstant, endInstant, statuses)
                .map(PaymentSum::getTotal)
                .orElse(BigDecimal.ZERO);
    }

    public PaymentResponse payPayment(String id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found"));

        if (payment.getStatus() != PaymentStatus.CREATED
                && payment.getStatus() != PaymentStatus.FAILED) {
            throw new IllegalStateException("Payment with current status cannot be processed");
        }

        Integer number = generatorService.generateIntegers().getFirst();

        if (number % 2 == 0) {
            log.info("Payment with id {} was successfully paid.", payment.getId());
            payment.setStatus(PaymentStatus.SUCCESS);
            paymentProducer.sendPaymentMessage(paymentMapper.toMessage(payment));
        } else {
            payment.setStatus(PaymentStatus.FAILED);
        }

        return paymentMapper.toResponse(paymentRepository.save(payment));
    }
}
