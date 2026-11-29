package org.ikigaidigital.domain.interest;

import java.util.Map;

/** Resolves the interest policy of a plan type; plan types without a policy earn no interest. */
public final class InterestPolicies {

    private final Map<String, InterestPolicy> byPlanType;

    public InterestPolicies(Map<String, InterestPolicy> byPlanType) {
        this.byPlanType = Map.copyOf(byPlanType);
    }

    /** The plans offered today. */
    public static InterestPolicies standard() {
        return new InterestPolicies(Map.of(
                "basic", new BasicInterestPolicy(),
                "student", new StudentInterestPolicy(),
                "premium", new PremiumInterestPolicy()));
    }

    // As in the original equals() chain: case-sensitive, and a null plan type throws NullPointerException
    // (maps built by Map.copyOf reject null lookups).
    public InterestPolicy forPlanType(String planType) {
        return byPlanType.getOrDefault(planType, InterestPolicy.NO_INTEREST);
    }
}
