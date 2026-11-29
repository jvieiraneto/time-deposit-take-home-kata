package org.ikigaidigital;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/**
 * Characterization tests: they pin what {@link TimeDepositCalculator#updateBalance} does today, quirks included,
 * so any refactor can prove it changed nothing.
 */
class TimeDepositCalculatorTest {

    private final TimeDepositCalculator calculator = new TimeDepositCalculator();

    private double balanceAfterOneUpdate(String planType, double balance, int days) {
        TimeDeposit deposit = new TimeDeposit(1, planType, balance, days);
        calculator.updateBalance(List.of(deposit));
        return deposit.getBalance();
    }

    @Nested
    class InterestByPlanAndDays {

        // 1200.00 gives round monthly amounts: basic 1.00, student 3.00, premium 5.00
        @ParameterizedTest(name = "{0} plan, {1} days -> {2}")
        @CsvSource({
                "basic,   30,  1200.00",
                "basic,   31,  1201.00",
                "basic,   366, 1201.00",
                "student, 30,  1200.00",
                "student, 31,  1203.00",
                "student, 365, 1203.00",
                "student, 366, 1200.00",
                "premium, 30,  1200.00",
                "premium, 45,  1200.00",
                "premium, 46,  1205.00",
                "premium, 366, 1205.00"
        })
        void addsOneMonthOfThePlanRate_onlyWithinThePlanDaysWindow(String planType, int days, double expectedBalance) {
            assertThat(balanceAfterOneUpdate(planType, 1200.00, days)).isEqualTo(expectedBalance);
        }
    }

    @Nested
    class Rounding {

        @ParameterizedTest(name = "{0} plan, balance {1}, {2} days -> {3}")
        @CsvSource({
                // 1234567.00 * 0.01 / 12 = 1028.8058... -> 1028.81
                "basic,   1234567.00, 45, 1235595.81",
                // 6.00 * 0.01 / 12 is stored as 0.0050000000000000001..., so HALF_UP rounds it up
                "basic,   6.00,       31, 6.01",
                // new BigDecimal(double) keeps the binary value: these interests (0.015, 0.075, 0.105) are stored
                // just below the half cent and round down; BigDecimal.valueOf would round them up
                "basic,   18.00,      31, 18.01",
                "basic,   90.00,      31, 90.07",
                "basic,   126.00,     31, 126.10",
                // operand order matters: balance * 0.03 / 12 = 0.024999... -> 0.02 (balance * (0.03 / 12) -> 0.03)
                "student, 10.00,      31, 10.02",
                // balance * 0.05 / 12 = 0.015000000000000001 -> 0.02 (balance * (0.05 / 12) -> 0.01)
                "premium, 3.60,       46, 3.62"
        })
        void roundsTheInterestToCents_halfUp_fromItsExactBinaryValue(String planType, double balance, int days,
                                                                     double expectedBalance) {
            assertThat(balanceAfterOneUpdate(planType, balance, days)).isEqualTo(expectedBalance);
        }
    }

    @Nested
    class PlanTypeMatching {

        @ParameterizedTest(name = "\"{0}\" earns nothing")
        @ValueSource(strings = {"gold", "", "Basic", "STUDENT", "Premium"})
        void unknownOrDifferentlyCasedPlanType_earnsNoInterest(String planType) {
            assertThat(balanceAfterOneUpdate(planType, 1200.00, 100)).isEqualTo(1200.00);
        }
    }

    @Nested
    class ListsAndRepeatedCalls {

        @Test
        void updatesEveryDepositInTheList_independently() {
            TimeDeposit basic = new TimeDeposit(1, "basic", 1200.00, 31);
            TimeDeposit expiredStudent = new TimeDeposit(2, "student", 1200.00, 366);
            TimeDeposit premium = new TimeDeposit(3, "premium", 1200.00, 46);
            TimeDeposit unknown = new TimeDeposit(4, "gold", 1200.00, 100);

            calculator.updateBalance(List.of(basic, expiredStudent, premium, unknown));

            assertThat(basic.getBalance()).isEqualTo(1201.00);
            assertThat(expiredStudent.getBalance()).isEqualTo(1200.00);
            assertThat(premium.getBalance()).isEqualTo(1205.00);
            assertThat(unknown.getBalance()).isEqualTo(1200.00);
        }

        @Test
        void emptyList_isAccepted() {
            assertThatCode(() -> calculator.updateBalance(List.of())).doesNotThrowAnyException();
        }

        @Test
        void eachCallAddsOneMonth_andLeavesIdPlanTypeAndDaysUntouched() {
            TimeDeposit deposit = new TimeDeposit(7, "basic", 1200.00, 31);

            calculator.updateBalance(List.of(deposit));
            calculator.updateBalance(List.of(deposit));

            // 1200.00 -> 1201.00 -> 1202.00 (1201.00 * 0.01 / 12 = 1.0008... -> 1.00)
            assertThat(deposit.getBalance()).isEqualTo(1202.00);
            assertThat(deposit.getId()).isEqualTo(7);
            assertThat(deposit.getPlanType()).isEqualTo("basic");
            assertThat(deposit.getDays()).isEqualTo(31);
        }
    }

    @Nested
    class NullInputs {

        @Test
        void nullPlanType_throwsNullPointerException_afterTheGracePeriod() {
            assertThatNullPointerException().isThrownBy(() -> balanceAfterOneUpdate(null, 1200.00, 31));
        }

        @Test
        void nullPlanType_isNotRead_withinTheGracePeriod() {
            assertThat(balanceAfterOneUpdate(null, 1200.00, 30)).isEqualTo(1200.00);
        }

        @Test
        void nullBalance_throwsNullPointerException() {
            TimeDeposit deposit = new TimeDeposit(1, "basic", null, 30);

            assertThatNullPointerException().isThrownBy(() -> calculator.updateBalance(List.of(deposit)));
        }
    }
}
