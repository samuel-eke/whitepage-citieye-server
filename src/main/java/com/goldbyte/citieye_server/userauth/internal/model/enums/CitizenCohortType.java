package com.goldbyte.citieye_server.userauth.internal.model.enums;

/**
 * Standard demographic cohort classifications used for zero-latency client UI routing
 * and server-side lifecycle policy enforcement.
 */
public enum CitizenCohortType {
    /**
     * Citizen under 16 years of age. Dependent on parent/guardian NIN.
     */
    MINOR,

    /**
     * Youth aged 16 through 17 under the 2-year transition grace period.
     */
    TRANSITIONING_ADULT,

    /**
     * Adult male citizen aged 18 and above.
     */
    ADULT_MALE,

    /**
     * Adult female citizen aged 18 and above.
     */
    ADULT_FEMALE
}

