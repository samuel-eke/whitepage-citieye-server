package com.goldbyte.citieye_server.userauth.internal.service;

import com.goldbyte.citieye_server.userauth.internal.constants.SecurityConstants;
import com.goldbyte.citieye_server.userauth.internal.model.CitizenAuthEntity;
import com.goldbyte.citieye_server.userauth.internal.model.enums.CitizenCohortType;
import com.goldbyte.citieye_server.userauth.internal.model.enums.GenderType;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;

/**
 * Service that handles creation and parsing of JSON Web Tokens (JWT).
 * Enriched with demographic and cohort claims for instant zero-latency client UI routing.
 */
@Service
public class JwtTokenService {

    @Autowired
    @Lazy
    private CitizenLifecycleService citizenLifecycleService;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(SecurityConstants.JWT_KEY.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Generates a signed JWT token for the specified username and authorities.
     * Used for administrators, officers, and generic authentication callers.
     *
     * @param username    the unique identifier of the user (e.g. email or citizen code)
     * @param authorities list of roles and permissions granted to the user
     * @return signed JWT token string
     */
    public String generateToken(String username, Collection<String> authorities) {
        return Jwts.builder()
                .issuer("CitiEye Community Governance")
                .subject("JWT Token CitiEye")
                .claim("username", username)
                .claim("authorities", String.join(",", authorities))
                .issuedAt(new Date())
                .expiration(new Date((new Date().getTime() + 86400000))) // 24 hours validity
                .signWith(getSigningKey()).compact();
    }

    /**
     * Generates an enriched JWT token for a Citizen containing demographic claims
     * (dob, gender, is_minor, cohort, has_nin) for zero-latency client UI hydration.
     */
    public String generateCitizenToken(CitizenAuthEntity citizen, Collection<String> authorities) {
        return generateCitizenToken(
                citizen.getCitizenCode(),
                citizen.getDateOfBirth(),
                citizen.getGender(),
                citizen.getNin(),
                authorities);
    }

    /**
     * Overloaded method to generate an enriched Citizen JWT from primitive attributes.
     */
    public String generateCitizenToken(
            String citizenCode,
            LocalDate dob,
            GenderType gender,
            String nin,
            Collection<String> authorities) {

        int age = citizenLifecycleService.calculateAge(dob);
        boolean isMinor = age < 16;
        CitizenCohortType cohort = citizenLifecycleService.resolveCohortType(dob, gender);
        boolean hasNin = (nin != null && !nin.isBlank());

        return Jwts.builder()
                .issuer("CitiEye Community Governance")
                .subject("JWT Token CitiEye")
                .claim("username", citizenCode)
                .claim("citizen_code", citizenCode)
                .claim("dob", dob != null ? dob.toString() : null)
                .claim("gender", gender != null ? gender.name() : null)
                .claim("is_minor", isMinor)
                .claim("cohort", cohort.name())
                .claim("has_nin", hasNin)
                .claim("authorities", String.join(",", authorities))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 86400000)) // 24 hours validity
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Parses and validates a JWT token and returns its claims.
     *
     * @param token the JWT token to parse
     * @return the claims contained in the token
     */
    public Claims getClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
