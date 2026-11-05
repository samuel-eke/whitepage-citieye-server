package com.goldbyte.citieye_server.education.internal.repo;

import com.goldbyte.citieye_server.education.internal.model.ChildTermResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChildTermResultRepository extends JpaRepository<ChildTermResult, Long> {

    List<ChildTermResult> findAllByCitizenCodeOrderByAcademicSessionDescTermNumberAsc(String citizenCode);

    List<ChildTermResult> findAllByCitizenCodeAndAcademicSessionAndClassGradeOrderByTermNumberAsc(
            String citizenCode, String academicSession, String classGrade);

    Optional<ChildTermResult> findByCitizenCodeAndAcademicSessionAndClassGradeAndTermNumber(
            String citizenCode, String academicSession, String classGrade, Integer termNumber);

    long countByCitizenCodeAndAcademicSessionAndClassGrade(
            String citizenCode, String academicSession, String classGrade);
}

