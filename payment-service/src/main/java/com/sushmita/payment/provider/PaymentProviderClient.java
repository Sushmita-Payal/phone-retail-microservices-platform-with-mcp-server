package com.sushmita.payment.provider;

import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentProviderClient {
    private final RestClient restClient;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public PaymentProviderClient(RestClient.Builder builder,
                                 CircuitBreakerFactory<?, ?> circuitBreakerFactory,
                                 @Value("${payment.provider.base-url}") String baseUrl) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public ProviderResponse charge(String orderId, BigDecimal amount) {
        return circuitBreakerFactory.create("paymentProvider").run(
                () -> restClient.post()
                        .uri("/provider/payments")
                        .body(new ProviderRequest(orderId, amount))
                        .retrieve()
                        .body(ProviderResponse.class),
                error -> new ProviderResponse(false, null));
    }
}

