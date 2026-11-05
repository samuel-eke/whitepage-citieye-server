package com.goldbyte.citieye_server.userauth.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;

/**
 * Entity representing a field officer's current professional employment declaration and details.
 * Linked to auth.admin_user via both primary key (officer_id) and business key (officer_code).
 * Personal workplace and role data are excluded from logging/toString for privacy.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "officer_employment", schema = "auth", indexes = {
        @Index(name = "idx_officer_employment_code", columnList = "officer_code"),
        @Index(name = "idx_officer_employment_officer_id", columnList = "officer_id"),
        @Index(name = "idx_officer_employment_status", columnList = "currently_employed")
}, uniqueConstraints = {
        @UniqueConstraint(name = "officer_employment_officer_code_key", columnNames = {"officer_code"}),
        @UniqueConstraint(name = "officer_employment_officer_id_key", columnNames = {"officer_id"})
})
public class OfficerEmployment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "officer_id", referencedColumnName = "id")
    private AdminUser officer;

    @NotNull
    @Size(max = 30)
    @Column(name = "officer_code", nullable = false, length = 30, unique = true)
    private String officerCode;

    @NotNull
    @Column(name = "currently_employed", nullable = false)
    private Boolean currentlyEmployed;

    @Size(max = 150)
    @Column(name = "role", length = 150)
    private String role;

    @Size(max = 255)
    @Column(name = "workplace_name", length = 255)
    private String workplaceName;

    @Column(name = "workplace_address", columnDefinition = "TEXT")
    private String workplaceAddress;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Override
    public String toString() {
        return "OfficerEmployment(id=" + id + ", officerCode=" + officerCode + ", currentlyEmployed=" + currentlyEmployed + ")";
    }
}
