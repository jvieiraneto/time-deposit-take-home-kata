package org.ikigaidigital.infrastructure.config;

import org.ikigaidigital.TimeDepositCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The legacy calculator cannot gain annotations, so it becomes a bean here; this is also where a different set of
// interest policies would be passed to it.
@Configuration(proxyBeanMethods = false)
class TimeDepositCalculatorConfig {

    @Bean
    TimeDepositCalculator timeDepositCalculator() {
        return new TimeDepositCalculator();
    }
}
