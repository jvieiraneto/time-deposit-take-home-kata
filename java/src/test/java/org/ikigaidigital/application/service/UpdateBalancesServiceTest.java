package org.ikigaidigital.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.ikigaidigital.application.service.InMemoryTimeDepositRepository.deposit;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.ikigaidigital.TimeDepositCalculator;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.model.Withdrawal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

class UpdateBalancesServiceTest {

    private final InMemoryTimeDepositRepository repository = new InMemoryTimeDepositRepository();
    private final UpdateBalancesService service = new UpdateBalancesService(repository, new TimeDepositCalculator());

    // Desk check: each row is one deposit before and after one month. Expected values were worked out apart from
    // this code base, as balance + interest rounded to cents, and match the legacy double arithmetic.
    @ParameterizedTest(name = "{0}, {1} days, {2} -> {3}")
    @CsvSource(textBlock = """
            # no interest in the first 30 days
            basic,    30, 1000.00, 1000.00
            # each plan on both sides of its limits
            basic,    31, 1000.00, 1000.83
            student,  31, 2000.00, 2005.00
            student, 365, 2000.00, 2005.00
            student, 366, 2000.00, 2000.00
            premium,  31, 5000.00, 5000.00
            premium,  45, 5000.00, 5000.00
            premium,  46, 5000.00, 5020.83
            # unknown or differently cased plans earn nothing
            gold,    100, 1000.00, 1000.00
            Basic,   100, 1000.00, 1000.00
            # legacy rounding of the exact binary value, and the operand order it depends on
            basic,    31,   18.00,   18.01
            basic,    31,   90.00,   90.07
            basic,    31,  126.00,  126.10
            student,  31,   10.00,   10.02
            premium,  46,    3.60,    3.62
            # the double sum lands above or below the cent: rounded back to the exact cents, never truncated
            basic,    31, 1000.10, 1000.93
            basic,    31,    6.18,    6.19
            # smallest balances
            basic,    31,    0.00,    0.00
            student,  31,    0.01,    0.01
            # large balances, up to the 15 significant digits a double holds exactly
            premium,  46, 9999999999.99, 10041666666.66
            basic,    31, 9999999999999.99, 10008333333333.32
            """)
    void updateAllBalances_storesOneMonthOfInterest_inCents(
            String planType, int days, String balance, String expected) {
        repository.store(deposit(1, planType, balance, days));

        service.updateAllBalances();

        assertThat(repository.balanceOf(1)).isEqualTo(new BigDecimal(expected));
    }

    @Test
    void updateAllBalances_updatesEveryDepositWithItsOwnPlan() {
        repository.store(
                deposit(1, "basic", "1000.00", 31),
                deposit(2, "student", "2000.00", 366),
                deposit(3, "premium", "5000.00", 46));

        service.updateAllBalances();

        assertThat(repository.balanceOf(1)).isEqualTo(new BigDecimal("1000.83"));
        assertThat(repository.balanceOf(2)).isEqualTo(new BigDecimal("2000.00"));
        assertThat(repository.balanceOf(3)).isEqualTo(new BigDecimal("5020.83"));
    }

    @Test
    void updateAllBalances_changesOnlyTheBalance_andIgnoresWithdrawals() {
        List<Withdrawal> withdrawals = List.of(new Withdrawal(10, new BigDecimal("100.00"), LocalDate.of(2026, 10, 1)));
        repository.store(new TimeDepositDetails(1, "basic", new BigDecimal("1000.00"), 31, withdrawals));

        service.updateAllBalances();

        assertThat(repository.findAll()).containsExactly(
                new TimeDepositDetails(1, "basic", new BigDecimal("1000.83"), 31, withdrawals));
    }

    @Test
    void updateAllBalances_calledTwice_appliesTwoMonths() {
        repository.store(deposit(1, "basic", "1000.00", 31));

        service.updateAllBalances();
        service.updateAllBalances();

        assertThat(repository.balanceOf(1)).isEqualTo(new BigDecimal("1001.66"));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void updateAllBalances_logsHowManyDepositsItUpdated(CapturedOutput output) {
        repository.store(deposit(1, "basic", "1000.00", 31), deposit(2, "gold", "1000.00", 31));

        service.updateAllBalances();

        assertThat(output).contains("Applied one month of interest to 2 time deposits");
    }

    @Test
    void updateAllBalances_withNoDeposits_doesNothing() {
        assertThatCode(service::updateAllBalances).doesNotThrowAnyException();
        assertThat(repository.findAll()).isEmpty();
    }
}
