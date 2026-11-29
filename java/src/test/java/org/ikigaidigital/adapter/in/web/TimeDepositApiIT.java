package org.ikigaidigital.adapter.in.web;

import static java.util.stream.Collectors.toMap;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;
import org.ikigaidigital.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;

// End to end: real HTTP on a random port, the whole application, PostgreSQL in a container.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(PostgresTestConfiguration.class)
class TimeDepositApiIT {

    @Autowired
    private RestTestClient client;
    @Autowired
    private JdbcTemplate jdbc;

    // Requests run in the server's own transactions, so every test commits; each starts from empty tables.
    @AfterEach
    void deleteAllRows() {
        jdbc.update("delete from withdrawals");
        jdbc.update("delete from time_deposits");
    }

    @Test
    void getTimeDeposits_returnsEveryDepositWithItsWithdrawals_orderedById() {
        jdbc.update("insert into time_deposits (id, plan_type, days, balance) values"
                + " (2, 'student', 100, 2000.00), (1, 'basic', 45, 1000.10)");
        jdbc.update("insert into withdrawals (id, time_deposit_id, amount, date) values"
                + " (11, 1, 25.50, '2026-02-05'), (10, 1, 50.00, '2026-01-05')");

        client.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)
                .expectBody().json("""
                        [
                          {"id": 1, "planType": "basic", "balance": 1000.10, "days": 45, "withdrawals": [
                            {"id": 10, "amount": 50.00, "date": "2026-01-05"},
                            {"id": 11, "amount": 25.50, "date": "2026-02-05"}]},
                          {"id": 2, "planType": "student", "balance": 2000.00, "days": 100, "withdrawals": []}
                        ]
                        """, JsonCompareMode.STRICT);
    }

    @Test
    void getTimeDeposits_returnsAnEmptyList_whenThereAreNone() {
        client.get().uri("/time-deposits").exchange()
                .expectStatus().isOk()
                .expectBody().json("[]", JsonCompareMode.STRICT);
    }

    @Test
    void postBalanceUpdates_appliesOneMonthOfInterestToEveryDeposit() {
        jdbc.update("insert into time_deposits (id, plan_type, days, balance) values"
                + " (1, 'basic', 30, 1000.00), (2, 'basic', 31, 1000.00),"
                + " (3, 'student', 365, 2000.00), (4, 'student', 366, 2000.00),"
                + " (5, 'premium', 45, 5000.00), (6, 'premium', 46, 5000.00),"
                + " (7, 'gold', 100, 1000.00), (8, 'basic', 31, 18.00), (9, 'basic', 31, 1000.10)");

        client.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();

        assertThat(balancesById()).containsExactlyInAnyOrderEntriesOf(Map.of(
                1, new BigDecimal("1000.00"),
                2, new BigDecimal("1000.83"),
                3, new BigDecimal("2005.00"),
                4, new BigDecimal("2000.00"),
                5, new BigDecimal("5000.00"),
                6, new BigDecimal("5020.83"),
                7, new BigDecimal("1000.00"),
                8, new BigDecimal("18.01"),
                9, new BigDecimal("1000.93")));
    }

    @Test
    void postBalanceUpdates_calledTwice_appliesTwoMonths() {
        jdbc.update("insert into time_deposits (id, plan_type, days, balance) values (1, 'basic', 31, 1000.00)");

        client.post().uri("/time-deposits/balance-updates").exchange().expectStatus().isNoContent();
        client.post().uri("/time-deposits/balance-updates").exchange().expectStatus().isNoContent();

        assertThat(balancesById()).containsExactly(Map.entry(1, new BigDecimal("1001.66")));
    }

    @Test
    void postBalanceUpdates_returnsNoContent_whenThereAreNoDeposits() {
        client.post().uri("/time-deposits/balance-updates").exchange()
                .expectStatus().isNoContent();

        assertThat(balancesById()).isEmpty();
    }

    private Map<Integer, BigDecimal> balancesById() {
        return jdbc.queryForList("select id, balance from time_deposits").stream()
                .collect(toMap(row -> (Integer) row.get("id"), row -> (BigDecimal) row.get("balance")));
    }
}
