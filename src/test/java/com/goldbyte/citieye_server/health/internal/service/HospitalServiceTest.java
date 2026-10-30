package com.goldbyte.citieye_server.health.internal.service;

import com.goldbyte.citieye_server.health.HospitalRegisteredEvent;
import com.goldbyte.citieye_server.health.internal.model.Hospital;
import com.goldbyte.citieye_server.health.internal.repo.HospitalRepository;
import com.goldbyte.citieye_server.userauth.UserAuthPublicService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HospitalServiceTest {

    @Mock
    private HospitalRepository hospitalRepository;

    @Mock
    private UserAuthPublicService userAuthPublicService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private Authentication authentication;

    private HospitalService hospitalService;

    @BeforeEach
    void setUp() {
        hospitalService = new HospitalService(hospitalRepository, userAuthPublicService, eventPublisher);
    }

    private void mockOfficerState(String officerCode, String state) {
        when(userAuthPublicService.getOfficerStateOfResidence(officerCode)).thenReturn(Optional.ofNullable(state));
    }

    private void mockAuthorities(String... roles) {
        doReturn(List.of(roles).stream()
                .map(SimpleGrantedAuthority::new)
                .toList())
                .when(authentication).getAuthorities();
    }

    @Test
    @DisplayName("Successfully registers hospital within officer's assigned state")
    void registerHospital_withinState_success() {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        mockOfficerState(officerCode, "Edo");
        mockAuthorities("field_officer_health");

        Hospital input = new Hospital();
        input.setHospitalName("Central Hospital Benin");
        input.setHospitalType("GENERAL_HOSPITAL");
        input.setCategory("PUBLIC");
        input.setState("Edo");
        input.setLga("Oredo");
        input.setAddress("Sapele Road, Benin City");
        input.setContactPhone("+2348033334444");
        input.setContactEmail("central@edohealth.gov.ng");
        input.setBedCapacity(250);
        input.setHasEmergencyServices(true);
        input.setHasMaternityServices(true);

        when(hospitalRepository.existsByHospitalNameIgnoreCaseAndLgaIgnoreCase("Central Hospital Benin", "Oredo"))
                .thenReturn(false);

        when(hospitalRepository.save(any(Hospital.class))).thenAnswer(invocation -> {
            Hospital h = invocation.getArgument(0);
            h.setId(101L);
            return h;
        });

        Hospital result = hospitalService.registerHospital(input, officerCode, authentication);

        assertThat(result.getId()).isEqualTo(101L);
        assertThat(result.getHospitalName()).isEqualTo("Central Hospital Benin");
        assertThat(result.getRegisteredByOfficerCode()).isEqualTo(officerCode);
        assertThat(result.getIsActive()).isTrue();
        assertThat(result.getCreatedAt()).isNotNull();

        // Verify domain event published
        ArgumentCaptor<HospitalRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(HospitalRegisteredEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        HospitalRegisteredEvent event = eventCaptor.getValue();
        assertThat(event.getHospitalId()).isEqualTo(101L);
        assertThat(event.getHospitalName()).isEqualTo("Central Hospital Benin");
        assertThat(event.getState()).isEqualTo("Edo");
        assertThat(event.getOfficerCode()).isEqualTo(officerCode);
    }

    @Test
    @DisplayName("Auto-resolves officer state if state is not provided in registration request")
    void registerHospital_missingState_autoResolvesFromOfficer() {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        mockOfficerState(officerCode, "Edo");
        mockAuthorities("field_officer_health");

        Hospital input = new Hospital();
        input.setHospitalName("Oredo Primary Health Centre");
        input.setHospitalType("PRIMARY_HEALTH_CENTER");
        input.setLga("Oredo");
        input.setAddress("Ring Road, Benin City");

        when(hospitalRepository.existsByHospitalNameIgnoreCaseAndLgaIgnoreCase("Oredo Primary Health Centre", "Oredo"))
                .thenReturn(false);
        when(hospitalRepository.save(any(Hospital.class))).thenAnswer(i -> {
            Hospital h = i.getArgument(0);
            h.setId(102L);
            return h;
        });

        Hospital result = hospitalService.registerHospital(input, officerCode, authentication);

        assertThat(result.getState()).isEqualTo("Edo");
        assertThat(result.getRegisteredByOfficerCode()).isEqualTo(officerCode);
    }

    @Test
    @DisplayName("Rejects registration outside officer's assigned state with 403 Forbidden")
    void registerHospital_outsideState_forbidden() {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        mockOfficerState(officerCode, "Edo");
        mockAuthorities("field_officer_health");

        Hospital input = new Hospital();
        input.setHospitalName("Lagos Island General Hospital");
        input.setHospitalType("GENERAL_HOSPITAL");
        input.setState("Lagos"); // Different state
        input.setLga("Lagos Island");
        input.setAddress("Broad Street, Lagos");

        assertThatThrownBy(() -> hospitalService.registerHospital(input, officerCode, authentication))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(rse.getReason()).contains("assigned state of residence: Edo");
                });

        verify(hospitalRepository, never()).save(any());
    }

    @Test
    @DisplayName("Super admin can register hospitals in any state")
    void registerHospital_superAdmin_anyState_success() {
        String officerCode = "CIT-SUPER-000001";
        mockAuthorities("super_admin");

        Hospital input = new Hospital();
        input.setHospitalName("National Hospital Abuja");
        input.setHospitalType("TERTIARY");
        input.setState("FCT");
        input.setLga("Abuja Municipal");
        input.setAddress("Garki, Abuja");

        when(hospitalRepository.existsByHospitalNameIgnoreCaseAndLgaIgnoreCase("National Hospital Abuja", "Abuja Municipal"))
                .thenReturn(false);
        when(hospitalRepository.save(any(Hospital.class))).thenAnswer(i -> {
            Hospital h = i.getArgument(0);
            h.setId(103L);
            return h;
        });

        Hospital result = hospitalService.registerHospital(input, officerCode, authentication);

        assertThat(result.getState()).isEqualTo("FCT");
        assertThat(result.getId()).isEqualTo(103L);
    }

    @Test
    @DisplayName("Rejects duplicate hospital in same LGA with 409 Conflict")
    void registerHospital_duplicate_conflict() {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        mockOfficerState(officerCode, "Edo");
        mockAuthorities("field_officer_health");

        Hospital input = new Hospital();
        input.setHospitalName("Central Hospital Benin");
        input.setHospitalType("GENERAL_HOSPITAL");
        input.setState("Edo");
        input.setLga("Oredo");
        input.setAddress("Sapele Road");

        when(hospitalRepository.existsByHospitalNameIgnoreCaseAndLgaIgnoreCase("Central Hospital Benin", "Oredo"))
                .thenReturn(true);

        assertThatThrownBy(() -> hospitalService.registerHospital(input, officerCode, authentication))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(rse.getReason()).contains("already exists in LGA: Oredo");
                });
    }

    @Test
    @DisplayName("getHospitals scopes results to officer's state")
    void getHospitals_scopedToState() {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        mockOfficerState(officerCode, "Edo");
        mockAuthorities("field_officer_health");

        Hospital h1 = new Hospital();
        h1.setId(1L);
        h1.setHospitalName("Central Hospital Benin");
        h1.setHospitalType("GENERAL_HOSPITAL");
        h1.setCategory("PUBLIC");
        h1.setState("Edo");
        h1.setLga("Oredo");

        when(hospitalRepository.findAllByStateIgnoreCase("Edo")).thenReturn(List.of(h1));

        List<Hospital> results = hospitalService.getHospitals(null, null, null, null, officerCode, authentication);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getHospitalName()).isEqualTo("Central Hospital Benin");
    }

    @Test
    @DisplayName("getHospitalById throws 403 when officer accesses hospital outside assigned state")
    void getHospitalById_crossState_forbidden() {
        String officerCode = "CIT-OFR-ED-ORE-000001";
        mockOfficerState(officerCode, "Edo");
        mockAuthorities("field_officer_health");

        Hospital lagosHospital = new Hospital();
        lagosHospital.setId(99L);
        lagosHospital.setHospitalName("Lagos General");
        lagosHospital.setState("Lagos");

        when(hospitalRepository.findById(99L)).thenReturn(Optional.of(lagosHospital));

        assertThatThrownBy(() -> hospitalService.getHospitalById(99L, officerCode, authentication))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {
                    ResponseStatusException rse = (ResponseStatusException) ex;
                    assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                });
    }
}
