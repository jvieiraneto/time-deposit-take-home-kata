package org.ikigaidigital;

import org.ikigaidigital.domain.interest.InterestPolicies;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Applies one month of interest to time deposits. A shared class: its API and behaviour must not change. */
public class TimeDepositCalculator {

    // No interest in the first 30 days for every plan offered today (README). Checked before the plan type is read,
    // as the original did: a plan with another grace period would move this check into the policies.
    private static final int GRACE_PERIOD_DAYS = 30;

    private final InterestPolicies interestPolicies;

    /** Calculates with the plans offered today ({@link InterestPolicies#standard()}). */
    public TimeDepositCalculator() {
        this(InterestPolicies.standard());
    }

    /** Calculates with the given policies, for example to add a plan. */
    public TimeDepositCalculator(InterestPolicies interestPolicies) {
        this.interestPolicies = interestPolicies;
    }

    /**
     * Adds one month of interest, rounded half up to cents, to the balance of each deposit; {@code days} does not
     * change. No plan earns interest in the first 30 days, and unknown plan types earn none.
     */
    public void updateBalance(List<TimeDeposit> xs) {
        for (TimeDeposit deposit : xs) {
            deposit.setBalance(deposit.getBalance() + roundedToCents(monthlyInterest(deposit)));
        }
    }

    private double monthlyInterest(TimeDeposit deposit) {
        if (deposit.getDays() <= GRACE_PERIOD_DAYS) {
            return 0;
        }
        return interestPolicies.forPlanType(deposit.getPlanType())
                .monthlyInterest(deposit.getBalance(), deposit.getDays());
    }

    // new BigDecimal(double) keeps the exact binary value, so an interest stored just below a half cent rounds down;
    // BigDecimal.valueOf would round some of those up (see TimeDepositCalculatorTest.Rounding).
    private static double roundedToCents(double interest) {
        return new BigDecimal(interest).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}
