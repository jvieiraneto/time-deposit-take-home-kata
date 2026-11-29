package org.ikigaidigital.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.ikigaidigital.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
class DatabaseSchemaIT {

    private static final String INSERT_DEPOSIT =
            "insert into time_deposits (id, plan_type, days, balance) values (?, ?, ?, ?)";
    private static final String INSERT_WITHDRAWAL =
            "insert into withdrawals (id, time_deposit_id, amount, date) values (?, ?, ?, ?)";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void depositAndWithdrawalWithEveryValue_areStored() {
        jdbc.update(INSERT_DEPOSIT, validDeposit());
        jdbc.update(INSERT_WITHDRAWAL, validWithdrawal());

        assertThat(jdbc.queryForObject("select balance from time_deposits where id = 1", BigDecimal.class))
                .isEqualTo(new BigDecimal("1000.10"));
        assertThat(jdbc.queryForObject("select amount from withdrawals where id = 10", BigDecimal.class))
                .isEqualTo(new BigDecimal("50.25"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"plan_type, 1", "days, 2", "balance, 3"})
    void depositWithoutARequiredValue_isRejected(String column, int position) {
        Object[] deposit = validDeposit();
        deposit[position] = null;

        assertThatThrownBy(() -> jdbc.update(INSERT_DEPOSIT, deposit))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("null value in column \"" + column + "\"");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"time_deposit_id, 1", "amount, 2", "date, 3"})
    void withdrawalWithoutARequiredValue_isRejected(String column, int position) {
        jdbc.update(INSERT_DEPOSIT, validDeposit());
        Object[] withdrawal = validWithdrawal();
        withdrawal[position] = null;

        assertThatThrownBy(() -> jdbc.update(INSERT_WITHDRAWAL, withdrawal))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("null value in column \"" + column + "\"");
    }

    @Test
    void withdrawalOfAnUnknownDeposit_isRejected() {
        assertThatThrownBy(() -> jdbc.update(INSERT_WITHDRAWAL, validWithdrawal()))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("violates foreign key constraint");
    }

    private static Object[] validDeposit() {
        return new Object[] {1, "basic", 45, new BigDecimal("1000.10")};
    }

    private static Object[] validWithdrawal() {
        return new Object[] {10, 1, new BigDecimal("50.25"), LocalDate.of(2026, 1, 5)};
    }
}
