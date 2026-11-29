package org.ikigaidigital.infrastructure.config;

import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.application.service.RetrieveTimeDepositsService;
import org.ikigaidigital.application.service.UpdateBalancesService;
import org.ikigaidigital.domain.port.in.RetrieveTimeDepositsUseCase;
import org.ikigaidigital.domain.port.in.UpdateBalancesUseCase;
import org.ikigaidigital.domain.port.out.TimeDepositRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ApplicationConfig {

    @Bean
    RetrieveTimeDepositsUseCase retrieveTimeDepositsUseCase(TimeDepositRepository repository) {
        return new RetrieveTimeDepositsService(repository);
    }

    @Bean
    UpdateBalancesUseCase updateBalancesUseCase(TimeDepositRepository repository) {
        return new UpdateBalancesService(repository, new TimeDepositCalculator());
    }
}
