package com.goldbyte.citieye_server.education.internal.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Entity tracking an adult citizen's active tertiary education enrollment
 * (university, polytechnic, college of education, etc.).
 */
@Getter
@Setter
@Entity
@Table(name = "adult_tertiary_profiles", schema = "education")
public class AdultTertiaryProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @NotNull
    @Size(max = 50)
    @Column(name = "citizen_code", nullable = false, unique = true, length = 50)
    private String citizenCode;

    @NotNull
    @Size(max = 255)
    @Column(name = "institution_name", nullable = false, length = 255)
    private String institutionName;

    @NotNull
    @Size(max = 50)
    @Column(name = "institution_type", nullable = false, length = 50)
    private String institutionType;

    @NotNull
    @Size(max = 255)
    @Column(name = "course_of_study", nullable = false, length = 255)
    private String courseOfStudy;

    @NotNull
    @Positive
    @Column(name = "duration_of_course_years", nullable = false)
    private Integer durationOfCourseYears;

    @NotNull
    @Size(max = 50)
    @Column(name = "current_level", nullable = false, length = 50)
    private String currentLevel;

    @NotNull
    @Size(max = 30)
    @Column(name = "current_semester", nullable = false, length = 30)
    private String currentSemester;

    @NotNull
    @Size(max = 50)
    @Column(name = "academic_session", nullable = false, length = 50)
    private String academicSession;

    @NotNull
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}

