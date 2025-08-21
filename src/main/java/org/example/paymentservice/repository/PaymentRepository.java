package org.example.paymentservice.repository;

import org.example.paymentservice.entity.Payment;
import org.example.paymentservice.entity.PaymentStatus;
import org.example.paymentservice.entity.PaymentSum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends MongoRepository<Payment, String> {
    Page<Payment> findAllByUserId(String userId, Pageable pageable);
    Page<Payment> findAllByStatusIn(List<PaymentStatus> statuses, Pageable pageable);

    @Aggregation(pipeline = {
            "{ '$match': { 'timestamp': { '$gte': ?0, '$lt': ?1 }, 'status': { '$in': ?2 } } }",
            "{ '$group': { '_id': null, 'total': { '$sum': '$payment_amount' } } }"
    })
    Optional<PaymentSum> getTotalSumForPeriod(Instant start, Instant end, List<PaymentStatus> statuses);

    boolean existsByOrderId(String orderId);
    Optional<Payment> findByOrderId(String orderId);
}
