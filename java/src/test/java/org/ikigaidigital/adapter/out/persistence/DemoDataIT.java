package org.ikigaidigital.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.List;
import org.ikigaidigital.domain.model.TimeDepositDetails;
import org.ikigaidigital.support.PostgresTestConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

// The other tests leave the demo data out (src/test/resources/application.properties); this one puts it back, as
// application.yml does.
@DataJpaTest(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/demo")
@Import({PostgresTestConfiguration.class, TimeDepositPersistenceAdapter.class})
class DemoDataIT {

    @Autowired
    private TimeDepositPersistenceAdapter adapter;

    @Test
    void demoData_holdsADepositOnEachSideOfEveryInterestLimit() {
        List<TimeDepositDetails> deposits = adapter.findAll();

        assertThat(deposits)
                .extracting(TimeDepositDetails::planType, TimeDepositDetails::days)
                .containsExactly(
                        tuple("basic", 30), tuple("basic", 31),
                        tuple("student", 365), tuple("student", 366),
                        tuple("premium", 45), tuple("premium", 46));
        assertThat(deposits).flatExtracting(TimeDepositDetails::withdrawals).hasSize(3);
    }
}
