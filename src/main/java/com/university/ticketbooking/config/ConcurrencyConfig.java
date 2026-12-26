package com.university.ticketbooking.config;

import com.university.ticketbooking.concurrency.AdmissionGate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Duration;

@Configuration
@EnableScheduling
public class ConcurrencyConfig {

    @Bean
    public AdmissionGate admissionGate(@Value("${booking.admission-capacity:50}") int capacity,
                                       @Value("${booking.admission-duration-seconds:300}") long seconds,
                                       @Value("${booking.admission-max-waiting:100}") int maxWaiting) {
        return new AdmissionGate(capacity, Duration.ofSeconds(seconds), maxWaiting);
    }

    /** Libere les threads en attente des le debut de l'arret, avant l'arret du serveur web. */
    @Bean
    public ApplicationListener<ContextClosedEvent> closeAdmission(AdmissionGate gate) {
        return event -> gate.close();
    }
}
