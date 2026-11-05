package com.goldbyte.citieye_server.citizen_profile.internal.dto;

import lombok.*;

import java.time.OffsetDateTime;

/**
 * Detailed DTO representation of adult marital and family demographics.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdultFamilyProfileDto {
    private Long id;
    private String citizenCode;
    private String gender;
    private String maritalStatus;
    private Integer numberOfWives;
    private Boolean hasChildren;
    private Integer numberOfChildren;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}

