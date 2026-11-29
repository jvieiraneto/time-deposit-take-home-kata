package org.ikigaidigital.domain.interest;

import java.util.Map;

/** Resolves the interest policy of a plan type; plan types without a policy earn no interest. */
public final class InterestPolicies {

    private final Map<String, InterestPolicy> byPlanType;

    /** Policies keyed by plan type; adding an entry adds a plan. */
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

    /**
     * The policy of {@code planType}, or {@link InterestPolicy#NO_INTEREST} when it has none. As in the original
     * {@code equals} chain, the match is case-sensitive and a null plan type throws {@link NullPointerException}
     * (maps built by {@link Map#copyOf} reject null lookups).
     */
    public InterestPolicy forPlanType(String planType) {
        return byPlanType.getOrDefault(planType, InterestPolicy.NO_INTEREST);
    }
}
