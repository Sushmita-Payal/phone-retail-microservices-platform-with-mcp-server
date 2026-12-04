package com.sushmita.payment.provider;

import java.math.BigDecimal;

public record ProviderRequest(String orderId, BigDecimal amount) {
}

