package com.goldbyte.citieye_server.education.internal.repo;

import com.goldbyte.citieye_server.education.internal.model.AdultTertiaryResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdultTertiaryResultRepository extends JpaRepository<AdultTertiaryResult, Long> {

    Optional<AdultTertiaryResult> findByCitizenCodeAndAcademicSessionAndAcademicLevelAndSemester(
            String citizenCode, String academicSession, String academicLevel, String semester);

    List<AdultTertiaryResult> findAllByCitizenCodeOrderByAcademicSessionDescSemesterAsc(String citizenCode);

    List<AdultTertiaryResult> findAllByCitizenCodeAndAcademicSessionAndAcademicLevelOrderBySemesterAsc(
            String citizenCode, String academicSession, String academicLevel);
}

