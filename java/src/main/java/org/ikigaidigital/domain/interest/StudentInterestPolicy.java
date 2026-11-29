package org.ikigaidigital.domain.interest;

/** Student plan: 3% a year, no interest after one year. */
public final class StudentInterestPolicy implements InterestPolicy {

    private static final double ANNUAL_RATE = 0.03;
    private static final int ONE_YEAR_IN_DAYS = 365;

    @Override
    public double monthlyInterest(double balance, int days) {
        return days > ONE_YEAR_IN_DAYS ? 0 : balance * ANNUAL_RATE / 12;
    }
}
