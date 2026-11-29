package org.ikigaidigital.domain.interest;

/** Basic plan: 1% a year. */
public final class BasicInterestPolicy implements InterestPolicy {

    private static final double ANNUAL_RATE = 0.01;

    @Override
    public double monthlyInterest(double balance, int days) {
        return balance * ANNUAL_RATE / 12;
    }
}
