package com.sushmita.payment.messaging;

import com.sushmita.payment.service.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentCommandListener {
    private final PaymentService service;

    public PaymentCommandListener(PaymentService service) {
        this.service = service;
    }

    @KafkaListener(topics = "payment.commands", groupId = "payment-service",
            properties = "spring.json.value.default.type=com.sushmita.payment.messaging.PaymentCommand")
    void handle(PaymentCommand command) {
        if ("PROCESS".equals(command.commandType())) {
            service.process(command);
        }
    }
}
