package com.sushmita.payment.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sushmita.payment.domain.Payment;
import com.sushmita.payment.domain.PaymentRepository;
import com.sushmita.payment.messaging.PaymentCommand;
import com.sushmita.payment.provider.PaymentProviderClient;
import com.sushmita.payment.provider.ProviderResponse;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock PaymentRepository repository;
    @Mock PaymentProviderClient client;
    @Mock KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void storesAndPublishesApprovedPayment() {
        when(repository.findByOrderId("ORDER-1")).thenReturn(Optional.empty());
        when(client.charge("ORDER-1", BigDecimal.TEN)).thenReturn(new ProviderResponse(true, "REF-1"));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        PaymentService service = new PaymentService(repository, client, kafkaTemplate);

        service.process(new PaymentCommand("EVENT-1", "PROCESS", "ORDER-1", BigDecimal.TEN, "CORR-1"));

        verify(repository).save(any(Payment.class));
        verify(kafkaTemplate).send(any(String.class), any(String.class), any());
    }
}

