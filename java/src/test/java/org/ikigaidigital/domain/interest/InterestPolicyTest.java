package org.ikigaidigital.domain.interest;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class InterestPolicyTest {

    @Nested
    class Basic {

        private final InterestPolicy policy = new BasicInterestPolicy();

        @ParameterizedTest(name = "{0} days")
        @ValueSource(ints = {31, 365, 366, 10_000})
        void earnsOneTwelfthOfOnePercent_withNoUpperDaysLimit(int days) {
            assertThat(policy.monthlyInterest(1200.00, days)).isEqualTo(1.00);
        }

        @Test
        void keepsTheOriginalOperandOrder() {
            // 18.00 * 0.01 / 12 is 0.015 (stored just below it); 18.00 * (0.01 / 12) would be 0.015000000000000001
            assertThat(policy.monthlyInterest(18.00, 31)).isEqualTo(0.015);
        }
    }

    @Nested
    class Student {

        private final InterestPolicy policy = new StudentInterestPolicy();

        @ParameterizedTest(name = "{0} days -> {1}")
        @CsvSource({"31, 3.00", "365, 3.00", "366, 0.00", "10000, 0.00"})
        void earnsOneTwelfthOfThreePercent_upToOneYear(int days, double expectedInterest) {
            assertThat(policy.monthlyInterest(1200.00, days)).isEqualTo(expectedInterest);
        }

        @Test
        void keepsTheOriginalOperandOrder() {
            // 10.00 * 0.03 / 12 = 0.024999999999999998; 10.00 * (0.03 / 12) would be 0.025
            assertThat(policy.monthlyInterest(10.00, 31)).isEqualTo(0.024999999999999998);
        }
    }

    @Nested
    class Premium {

        private final InterestPolicy policy = new PremiumInterestPolicy();

        @ParameterizedTest(name = "{0} days -> {1}")
        @CsvSource({"31, 0.00", "45, 0.00", "46, 5.00", "10000, 5.00"})
        void earnsOneTwelfthOfFivePercent_after45Days(int days, double expectedInterest) {
            assertThat(policy.monthlyInterest(1200.00, days)).isEqualTo(expectedInterest);
        }

        @Test
        void keepsTheOriginalOperandOrder() {
            // 3.60 * 0.05 / 12 = 0.015000000000000001; 3.60 * (0.05 / 12) would be 0.015
            assertThat(policy.monthlyInterest(3.60, 46)).isEqualTo(0.015000000000000001);
        }
    }

    @Test
    void noInterest_isAlwaysZero() {
        assertThat(InterestPolicy.NO_INTEREST.monthlyInterest(1200.00, 100)).isZero();
    }
}
