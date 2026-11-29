package org.ikigaidigital;

import static org.assertj.core.api.Assertions.assertThat;

import org.ikigaidigital.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

// Starts the application through its main method, as a real run does: Flyway migrates and JPA starts on PostgreSQL.
@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@Import(PostgresTestConfiguration.class)
class TimeDepositApplicationIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void application_startsFromItsMainMethod_withEmptyTables() {
        assertThat(jdbc.queryForObject("select count(*) from time_deposits", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from withdrawals", Integer.class)).isZero();
    }
}
