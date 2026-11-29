package org.ikigaidigital.domain.interest;

/**
 * Interest rule of one plan type: the monthly interest a deposit earns once the grace period is over. Returns the
 * unrounded amount; the calculator rounds it once.
 * <p>
 * Plans with an annual rate compute {@code balance * annualRate / 12}, in that order, as the original calculator
 * did: {@code balance * (annualRate / 12)} gives different results in floating point.
 */
@FunctionalInterface
public interface InterestPolicy {

    /** For plan types without a policy, including unknown ones. */
    InterestPolicy NO_INTEREST = (balance, days) -> 0;

    double monthlyInterest(double balance, int days);
}
