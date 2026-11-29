package org.ikigaidigital;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Oracle test: compares {@link TimeDepositCalculator} with a verbatim copy of the original algorithm over seeded
 * random deposits, so a refactor cannot change any result, not even in the last bit.
 */
class TimeDepositCalculatorOracleTest {

    // Fixed seed: a failure always reproduces with the same inputs. With this sample size and input mix, every subtle
    // breakage tried (BigDecimal.valueOf rounding, operand order of each plan, each boundary off by one) was caught
    // for 50 seeds out of 50; with 10,000 uniform inputs some slipped through for up to 32 seeds out of 50.
    private static final long SEED = 20261129L;
    private static final int DEPOSITS = 50_000;
    private static final int MONTHS = 3;
    private static final int MAX_DAYS = 800;
    private static final int[] BOUNDARY_DAYS = {0, 1, 29, 30, 31, 32, 44, 45, 46, 47, 364, 365, 366, 367};
    // The known plans, an unknown one and a differently cased one; null plan types are pinned in TimeDepositCalculatorTest.
    private static final List<String> PLAN_TYPES = List.of("basic", "student", "premium", "gold", "Premium");

    @Test
    void producesExactlyTheSameBalancesAsTheOriginalAlgorithm_monthAfterMonth() {
        Random random = new Random(SEED);
        List<TimeDeposit> expected = new ArrayList<>();
        List<TimeDeposit> actual = new ArrayList<>();
        for (int id = 1; id <= DEPOSITS; id++) {
            String planType = PLAN_TYPES.get(random.nextInt(PLAN_TYPES.size()));
            double balance = randomBalance(random);
            int days = randomDays(random);
            expected.add(new TimeDeposit(id, planType, balance, days));
            actual.add(new TimeDeposit(id, planType, balance, days));
        }
        LegacyTimeDepositCalculator oracle = new LegacyTimeDepositCalculator();
        TimeDepositCalculator calculator = new TimeDepositCalculator();

        for (int month = 1; month <= MONTHS; month++) {
            oracle.updateBalance(expected);
            calculator.updateBalance(actual);

            for (int i = 0; i < DEPOSITS; i++) {
                TimeDeposit original = expected.get(i);
                assertThat(actual.get(i).getBalance())
                        .as("month %d, deposit %d (%s plan, %d days)",
                                month, original.getId(), original.getPlanType(), original.getDays())
                        .isEqualTo(original.getBalance());
            }
        }
    }

    // Half anywhere in 0..800, half exactly on or next to a boundary of a plan's days window.
    private static int randomDays(Random random) {
        if (random.nextBoolean()) {
            return random.nextInt(MAX_DAYS + 1);
        }
        return BOUNDARY_DAYS[random.nextInt(BOUNDARY_DAYS.length)];
    }

    // A third each: whole-cent balances over many orders of magnitude (what the database will store); arbitrary
    // doubles; round amounts in tenths, whose interest often lands exactly on a half cent (student 10.00 -> 0.025),
    // where the rounding mode and the operand order decide the result.
    private static double randomBalance(Random random) {
        return switch (random.nextInt(3)) {
            case 0 -> random.nextLong((long) Math.pow(10, 1 + random.nextInt(11))) / 100.0;
            case 1 -> random.nextDouble() * 1_000_000;
            default -> random.nextInt(100_000) / 10.0;
        };
    }
}
