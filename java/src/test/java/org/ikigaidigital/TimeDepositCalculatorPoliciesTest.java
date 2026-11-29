package org.ikigaidigital;

import org.ikigaidigital.domain.interest.InterestPolicies;
import org.ikigaidigital.domain.interest.InterestPolicy;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TimeDepositCalculatorPoliciesTest {

    // 10.004 rounds to 10.00: the calculator still rounds whatever a policy returns
    private final InterestPolicy gold = (balance, days) -> 10.004;
    private final TimeDepositCalculator calculator = new TimeDepositCalculator(new InterestPolicies(Map.of("gold", gold)));

    @Test
    void aRegisteredPlan_earnsItsPolicyInterest_roundedToCents() {
        TimeDeposit deposit = new TimeDeposit(1, "gold", 1000.00, 31);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(1010.00);
    }

    @Test
    void aRegisteredPlan_earnsNothing_withinTheGracePeriod() {
        TimeDeposit deposit = new TimeDeposit(1, "gold", 1000.00, 30);

        calculator.updateBalance(List.of(deposit));

        assertThat(deposit.getBalance()).isEqualTo(1000.00);
    }

    @Test
    void plansMissingFromTheGivenPolicies_earnNothing() {
        TimeDeposit basic = new TimeDeposit(1, "basic", 1200.00, 31);

        calculator.updateBalance(List.of(basic));

        assertThat(basic.getBalance()).isEqualTo(1200.00);
    }
}
