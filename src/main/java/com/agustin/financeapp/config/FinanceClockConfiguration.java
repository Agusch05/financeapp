package com.agustin.financeapp.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class FinanceClockConfiguration {
    @Bean
    Clock financeClock(@Value("${financeapp.time.zone:America/Montevideo}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
