package com.farm.equipmentrental.config;

import com.razorpay.RazorpayClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RazorpayConfig {

    @Value("${razorpay.key.id:dummy}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret:dummy}")
    private String razorpayKeySecret;

    @Bean
    public RazorpayClient razorpayClient() {
        try {
            return new RazorpayClient(razorpayKeyId, razorpayKeySecret);
        } catch (Exception e) {
            System.err.println("Razorpay configuration error: " + e.getMessage());
            // Return null client for testing without actual credentials
            return null;
        }
    }

    public String getRazorpayKeyId() {
        return razorpayKeyId;
    }
}