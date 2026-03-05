package org.example.notificationservice.dto;

public record DeliveryResult(boolean success,
                             boolean retryable,
                             String providerResponse,
                             String errorMessage,
                             int attemptNumber) {
}
