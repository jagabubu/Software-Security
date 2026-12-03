package com.northbridge.casevault.repository;

import com.northbridge.casevault.model.CaseReport;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

public interface CaseReportRepository extends Repository<CaseReport, Long> {

    CaseReport save(CaseReport report);

    List<CaseReport> findAllByIncidentCaseIdOrderByGeneratedAtDesc(Long caseId);

    List<CaseReport> findAllByIncidentCaseIdAndApprovedTrueOrderByGeneratedAtDesc(Long caseId);

    // Always looked up by report id AND case id
    Optional<CaseReport> findByIdAndIncidentCaseId(Long id, Long caseId);
}