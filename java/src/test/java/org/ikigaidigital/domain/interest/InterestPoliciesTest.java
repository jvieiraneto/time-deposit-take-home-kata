package org.ikigaidigital.domain.interest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class InterestPoliciesTest {

    private final InterestPolicies standard = InterestPolicies.standard();

    @Test
    void standard_resolvesEachOfferedPlanToItsPolicy() {
        assertThat(standard.forPlanType("basic")).isInstanceOf(BasicInterestPolicy.class);
        assertThat(standard.forPlanType("student")).isInstanceOf(StudentInterestPolicy.class);
        assertThat(standard.forPlanType("premium")).isInstanceOf(PremiumInterestPolicy.class);
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"gold", "", "Basic", "STUDENT", "Premium"})
    void unknownOrDifferentlyCasedPlanType_resolvesToNoInterest(String planType) {
        assertThat(standard.forPlanType(planType)).isSameAs(InterestPolicy.NO_INTEREST);
    }

    @Test
    void nullPlanType_throwsNullPointerException_likeTheOriginalEqualsChain() {
        assertThatNullPointerException().isThrownBy(() -> standard.forPlanType(null));
    }

    @Test
    void aNewPlan_isAddedByRegisteringItsPolicy() {
        InterestPolicy gold = (balance, days) -> balance * 0.07 / 12;

        InterestPolicies policies = new InterestPolicies(Map.of("gold", gold));

        assertThat(policies.forPlanType("gold")).isSameAs(gold);
    }

    @Test
    void laterChangesToTheGivenMap_doNotAffectTheRegistry() {
        Map<String, InterestPolicy> source = new HashMap<>();
        InterestPolicies policies = new InterestPolicies(source);

        source.put("gold", (balance, days) -> 1.00);

        assertThat(policies.forPlanType("gold")).isSameAs(InterestPolicy.NO_INTEREST);
    }
}
