package org.ikigaidigital.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.ikigaidigital.application.service.InMemoryTimeDepositRepository.deposit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.model.Withdrawal;
import org.junit.jupiter.api.Test;

class RetrieveTimeDepositsServiceTest {

    private final InMemoryTimeDepositRepository repository = new InMemoryTimeDepositRepository();
    private final RetrieveTimeDepositsService service = new RetrieveTimeDepositsService(repository);

    @Test
    void retrieveAll_returnsEveryStoredDepositWithItsWithdrawals() {
        TimeDepositDetails withWithdrawals = new TimeDepositDetails(1, "basic", new BigDecimal("1000.00"), 31,
                List.of(new Withdrawal(10, new BigDecimal("100.00"), LocalDate.of(2026, 10, 1))));
        TimeDepositDetails withoutWithdrawals = deposit(2, "premium", "5000.00", 46);
        repository.store(withoutWithdrawals, withWithdrawals);

        assertThat(service.retrieveAll()).containsExactly(withWithdrawals, withoutWithdrawals);
    }

    @Test
    void retrieveAll_returnsAnEmptyList_whenNothingIsStored() {
        assertThat(service.retrieveAll()).isEmpty();
    }
}
