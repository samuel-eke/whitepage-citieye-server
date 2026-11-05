package com.goldbyte.citieye_server.userauth.internal.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CitizenRegResponse {
    private Long id;
    private String email;
    private String phoneNumber;
    private String nin;
    private String parentNin;
    private Boolean isMinor;
    private String cohortType;
    private String firstName;
    private String middleName;
    private String lastName;
    private String gender;
    private String address;
    private String stateOfResidence;
    private String lga;
    private String residenceLga;
    private String citizenCode;
    private String userRole;
    private String cohortPlacement;
    private Integer age;
    private String message;
    private String data; // this is for jwt and other tokens
}
