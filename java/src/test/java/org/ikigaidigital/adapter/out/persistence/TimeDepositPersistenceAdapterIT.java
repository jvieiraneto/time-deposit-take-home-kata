package org.ikigaidigital.adapter.out.persistence;

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.domain.model.Withdrawal;
import org.ikigaidigital.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import({PostgresTestConfiguration.class, TimeDepositPersistenceAdapter.class})
class TimeDepositPersistenceAdapterIT {

    @Autowired
    private TimeDepositPersistenceAdapter adapter;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private Statistics statistics;

    @BeforeEach
    void insertDepositsOutOfOrder() {
        jdbc.update("insert into time_deposits (id, plan_type, days, balance) values"
                + " (3, 'premium', 60, 3000.00), (1, 'basic', 45, 1000.10), (2, 'student', 100, 2000.00)");
        jdbc.update("insert into withdrawals (id, time_deposit_id, amount, date) values"
                + " (11, 1, 25.50, '2026-02-05'), (12, 3, 1.00, '2026-03-01'), (10, 1, 50.00, '2026-01-05')");
        statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    // The other tests roll back; only the one running without a transaction commits its rows.
    @AfterEach
    void deleteCommittedRows() {
        jdbc.update("delete from withdrawals");
        jdbc.update("delete from time_deposits");
    }

    @Test
    void findAll_returnsEveryDepositWithItsWithdrawals_orderedById() {
        assertThat(adapter.findAll()).containsExactly(
                new TimeDepositDetails(1, "basic", new BigDecimal("1000.10"), 45, List.of(
                        new Withdrawal(10, new BigDecimal("50.00"), LocalDate.of(2026, 1, 5)),
                        new Withdrawal(11, new BigDecimal("25.50"), LocalDate.of(2026, 2, 5)))),
                new TimeDepositDetails(2, "student", new BigDecimal("2000.00"), 100, List.of()),
                new TimeDepositDetails(3, "premium", new BigDecimal("3000.00"), 60, List.of(
                        new Withdrawal(12, new BigDecimal("1.00"), LocalDate.of(2026, 3, 1)))));
    }

    @Test
    void findAll_loadsDepositsAndWithdrawalsInOneQuery() {
        adapter.findAll();

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void updateBalances_writesTheGivenBalances_andLeavesTheOthersUnchanged() {
        adapter.updateBalances(Map.of(1, new BigDecimal("1000.93"), 3, new BigDecimal("3012.50")));
        entityManager.flush();

        assertThat(balancesById()).containsExactlyInAnyOrderEntriesOf(Map.of(
                1, new BigDecimal("1000.93"), 2, new BigDecimal("2000.00"), 3, new BigDecimal("3012.50")));
    }

    @Test
    void updateBalances_sendsTheUpdatesInOneJdbcBatch() {
        adapter.updateBalances(Map.of(
                1, new BigDecimal("1000.93"), 2, new BigDecimal("2005.00"), 3, new BigDecimal("3012.50")));
        entityManager.flush();

        // One select loads the deposits; the three updates share one batched statement.
        assertThat(statistics.getEntityUpdateCount()).isEqualTo(3);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void updateBalances_commits_whenTheCallerHasNoTransaction() {
        adapter.updateBalances(Map.of(2, new BigDecimal("2005.00")));

        assertThat(balancesById()).containsEntry(2, new BigDecimal("2005.00"));
    }

    private Map<Integer, BigDecimal> balancesById() {
        return jdbc.queryForList("select id, balance from time_deposits").stream()
                .collect(toMap(row -> (Integer) row.get("id"), row -> (BigDecimal) row.get("balance")));
    }
}
