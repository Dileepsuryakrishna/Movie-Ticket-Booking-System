package com.movieticket.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MockPaymentGateway {
    private final String result;

    public MockPaymentGateway(@Value("${app.mock-payment.result:SUCCESS}") String result) {
        this.result = result;
    }

    public boolean authorize(String providerReference) {
        return "SUCCESS".equalsIgnoreCase(result);
    }
}
