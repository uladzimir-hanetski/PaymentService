package org.example.paymentservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.paymentservice.dto.PaymentRequest;
import org.example.paymentservice.dto.PaymentResponse;
import org.example.paymentservice.entity.PaymentStatus;
import org.example.paymentservice.service.PaymentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponse> createPayment(@Valid @RequestBody PaymentRequest paymentRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.createPayment(paymentRequest));
    }

    @GetMapping("/order_id/{id}")
    public ResponseEntity<Page<PaymentResponse>> findPaymentsByOrderId(@PathVariable("id") String orderId,
                                                                       Pageable pageable) {
        return ResponseEntity.ok().body(paymentService.findPaymentsByOrderId(orderId, pageable));
    }

    @GetMapping("/user_id/{id}")
    public ResponseEntity<Page<PaymentResponse>> findPaymentsByUserId(@PathVariable("id") String userId,
                                                                      Pageable pageable) {
        return ResponseEntity.ok().body(paymentService.findPaymentsByUserId(userId, pageable));
    }

    @GetMapping("/statuses")
    public ResponseEntity<Page<PaymentResponse>> findPaymentsByStatuses(@RequestParam List<PaymentStatus> statuses,
                                                                      Pageable pageable) {
        return ResponseEntity.ok().body(paymentService.findPaymentsByStatuses(statuses, pageable));
    }

    @GetMapping("/total_sum")
    public ResponseEntity<BigDecimal> findTotalSumForPeriod(@RequestParam("start") LocalDate start,
                                                            @RequestParam("end") LocalDate end) {
        return ResponseEntity.ok().body(paymentService.getTotalSumForPeriod(start, end));
    }

    @PostMapping("/{id}/pay")
    public ResponseEntity<PaymentResponse> payPayment(@PathVariable("id") String id) {
        return ResponseEntity.ok().body(paymentService.payPayment(id));
    }
}
