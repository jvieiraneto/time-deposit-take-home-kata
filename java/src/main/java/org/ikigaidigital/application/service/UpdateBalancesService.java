package org.ikigaidigital.application.service;

import static java.util.stream.Collectors.toMap;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.ikigaidigital.TimeDeposit;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.port.in.UpdateBalancesUseCase;
import org.ikigaidigital.domain.port.out.TimeDepositRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The update use case: runs the legacy calculator over every stored time deposit. */
@Service
public class UpdateBalancesService implements UpdateBalancesUseCase {

    private static final Logger log = LoggerFactory.getLogger(UpdateBalancesService.class);

    private final TimeDepositRepository repository;
    private final TimeDepositCalculator calculator;

    public UpdateBalancesService(TimeDepositRepository repository, TimeDepositCalculator calculator) {
        this.repository = repository;
        this.calculator = calculator;
    }

    /**
     * Loads every deposit, converts it to the legacy {@link TimeDeposit}, lets {@link TimeDepositCalculator} add one
     * month of interest, rounds each new balance to cents and writes them all back, in one transaction.
     */
    @Override
    @Transactional
    public void updateAllBalances() {
        List<TimeDeposit> deposits = repository.findAll().stream()
                .map(UpdateBalancesService::toLegacy)
                .toList();
        calculator.updateBalance(deposits);
        repository.updateBalances(deposits.stream()
                .collect(toMap(TimeDeposit::getId, deposit -> toMoney(deposit.getBalance()))));
        log.info("Applied one month of interest to {} time deposits", deposits.size());
    }

    // The legacy calculator works on double balances; NUMERIC(15, 2) values convert to the nearest double.
    private static TimeDeposit toLegacy(TimeDepositDetails deposit) {
        return new TimeDeposit(deposit.id(), deposit.planType(), deposit.balance().doubleValue(), deposit.days());
    }

    // The calculator adds interest rounded to cents to a double, so the sum carries binary noise (1000.10 + 0.83 is
    // 1000.9300000000001). For any balance NUMERIC(15, 2) holds the noise is far below half a cent, so rounding to
    // cents gives back the exact decimal sum.
    private static BigDecimal toMoney(double balance) {
        return BigDecimal.valueOf(balance).setScale(2, RoundingMode.HALF_UP);
    }
}
