package com.sushmita.payment.service;

import com.sushmita.payment.domain.Payment;
import com.sushmita.payment.domain.Payment.PaymentStatus;
import com.sushmita.payment.domain.PaymentRepository;
import com.sushmita.payment.messaging.PaymentCommand;
import com.sushmita.payment.messaging.PaymentEvent;
import com.sushmita.payment.provider.PaymentProviderClient;
import com.sushmita.payment.provider.ProviderResponse;
import java.time.Instant;
import java.util.UUID;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
    private final PaymentRepository repository;
    private final PaymentProviderClient providerClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public PaymentService(PaymentRepository repository, PaymentProviderClient providerClient,
                          KafkaTemplate<String, Object> kafkaTemplate) {
        this.repository = repository;
        this.providerClient = providerClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void process(PaymentCommand command) {
        Payment payment = repository.findByOrderId(command.orderId()).orElseGet(() -> create(command));
        publish(payment, command.correlationId());
    }

    private Payment create(PaymentCommand command) {
        ProviderResponse providerResponse = providerClient.charge(command.orderId(), command.amount());
        boolean approved = providerResponse != null && providerResponse.approved();
        Instant now = Instant.now();
        return repository.save(new Payment("PAY-" + UUID.randomUUID(), command.orderId(), command.amount(),
                approved ? PaymentStatus.COMPLETED : PaymentStatus.FAILED,
                approved ? providerResponse.providerReference() : null,
                approved ? null : "Payment provider unavailable or declined",
                now, now));
    }

    private void publish(Payment payment, String correlationId) {
        String type = payment.status() == PaymentStatus.COMPLETED ? "PAYMENT_COMPLETED" : "PAYMENT_FAILED";
        PaymentEvent event = new PaymentEvent(UUID.randomUUID().toString(), type, 1,
                payment.orderId(), payment.paymentId(), correlationId, Instant.now(), payment.failureReason());
        kafkaTemplate.send("payment.events", payment.orderId(), event);
    }
}

