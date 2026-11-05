package com.goldbyte.citieye_server.userauth;

import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Public service interface exposed by the {@code userauth} module to other application modules.
 * Complies with Spring Modulith module boundaries by providing cross-module access without
 * leaking internal models or repositories.
 */
public interface UserAuthPublicService {

    /**
     * Resolves the state of residence for an officer or administrative user by citizen/officer code.
     *
     * @param officerCode the citizen code of the officer
     * @return an Optional containing the formatted state name (e.g., "Edo", "Cross River"),
     *         or empty if not found or no state is set
     */
    Optional<String> getOfficerStateOfResidence(String officerCode);

    /**
     * Resolves the LGA of residence for an officer or administrative user by citizen/officer code.
     *
     * @param officerCode the citizen code of the officer
     * @return an Optional containing the residence LGA, or empty if not found or not set
     */
    default Optional<String> getOfficerResidenceLga(String officerCode) {
        return Optional.empty();
    }

    /**
     * Verifies if caller is authorized to view or manage the given child's records.
     * Allowed if caller is the child themselves, or if caller's NIN matches child's parent NIN,
     * or if caller is an administrator.
     */
    boolean isAuthorizedForChild(String callerCitizenCode, String childCitizenCode, Authentication authentication);

    /**
     * Resolves the gender of a citizen or officer by citizen code (e.g., "MALE", "FEMALE").
     *
     * @param citizenCode the citizen code
     * @return an Optional containing the gender string, or empty if not found
     */
    Optional<String> getCitizenGender(String citizenCode);

    /**
     * Resolves the date of birth of a citizen or officer by citizen code.
     *
     * @param citizenCode the citizen code
     * @return an Optional containing the date of birth, or empty if not found
     */
    Optional<LocalDate> getCitizenDateOfBirth(String citizenCode);

    /**
     * Verifies whether the citizen complies with NIN requirements for adult profile operations.
     * Returns true if citizen is under 18 (minors and 16-17 grace period), or if citizen is >= 18 and has an individual NIN.
     * Returns false if citizen is >= 18 without an individual adult NIN.
     *
     * @param citizenCode the citizen code
     * @return true if compliant with adult NIN policy, false otherwise
     */
    boolean isAdultNinCompliant(String citizenCode);
}
