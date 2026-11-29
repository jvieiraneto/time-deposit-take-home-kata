package org.ikigaidigital.domain.interest;

/** Premium plan: 5% a year, interest starts after 45 days. */
public final class PremiumInterestPolicy implements InterestPolicy {

    private static final double ANNUAL_RATE = 0.05;
    private static final int DAYS_WITHOUT_INTEREST = 45;

    @Override
    public double monthlyInterest(double balance, int days) {
        return days > DAYS_WITHOUT_INTEREST ? balance * ANNUAL_RATE / 12 : 0;
    }
}
