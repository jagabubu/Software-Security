package com.northbridge.casevault.service;

import com.northbridge.casevault.exception.InvalidTransitionException;
import com.northbridge.casevault.exception.NotFoundException;
import com.northbridge.casevault.model.CaseReport;
import com.northbridge.casevault.model.IncidentCase;
import com.northbridge.casevault.model.RemediationAction;
import com.northbridge.casevault.model.Role;
import com.northbridge.casevault.model.User;
import com.northbridge.casevault.repository.CaseReportRepository;
import com.northbridge.casevault.repository.RemediationActionRepository;
import com.northbridge.casevault.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ReportService {

    private static final int MAX_REPORT_LENGTH = 4000;

    private final IncidentCaseService caseService;
    private final UserRepository userRepository;
    private final RemediationActionRepository actionRepository;
    private final CaseReportRepository reportRepository;
    private final AuditService auditService;

    public ReportService(IncidentCaseService caseService,
                         UserRepository userRepository,
                         RemediationActionRepository actionRepository,
                         CaseReportRepository reportRepository,
                         AuditService auditService) {
        this.caseService = caseService;
        this.userRepository = userRepository;
        this.actionRepository = actionRepository;
        this.reportRepository = reportRepository;
        this.auditService = auditService;
    }

    public CaseReport generate(String username, Long caseId) {
        User user = loadUser(username);
        String target = "case:" + caseId;

        Optional<IncidentCase> visible = caseService.findVisibleCase(username, caseId);
        if (visible.isEmpty()) {
            auditService.record(username, "GENERATE_REPORT", target, "DENIED");
            throw new NotFoundException("Case not found");
        }
        if (user.getRole() != Role.ANALYST && user.getRole() != Role.CASE_MANAGER) {
            auditService.record(username, "GENERATE_REPORT", target, "DENIED");
            throw new AccessDeniedException("Not allowed");
        }

        IncidentCase incident = visible.get();
        List<RemediationAction> actions =
                actionRepository.findAllByIncidentCaseIdOrderByCreatedAtAsc(caseId);

        CaseReport saved = reportRepository.save(
                new CaseReport(incident, user, buildContent(incident, actions)));

        auditService.record(username, "GENERATE_REPORT",
                target + " report:" + saved.getId(), "SUCCESS");
        return saved;
    }

    public void approve(String username, Long caseId, Long reportId) {
        User user = loadUser(username);
        String target = "report:" + reportId;

        if (caseService.findVisibleCase(username, caseId).isEmpty()) {
            auditService.record(username, "APPROVE_REPORT", target, "DENIED");
            throw new NotFoundException("Case not found");
        }
        if (user.getRole() != Role.CASE_MANAGER) {
            auditService.record(username, "APPROVE_REPORT", target, "DENIED");
            throw new AccessDeniedException("Not allowed");
        }

        CaseReport report = reportRepository.findByIdAndIncidentCaseId(reportId, caseId)
                .orElseThrow(() -> {
                    auditService.record(username, "APPROVE_REPORT", target, "DENIED");
                    return new NotFoundException("Report not found");
                });

        if (report.isApproved()) {
            auditService.record(username, "APPROVE_REPORT", target, "DENIED");
            throw new InvalidTransitionException("Report already approved");
        }

        report.approve(user);
        reportRepository.save(report);
        auditService.record(username, "APPROVE_REPORT", target, "SUCCESS");
    }

    public List<CaseReport> listReports(String username, Long caseId) {
        User user = loadUser(username);

        if (caseService.findVisibleCase(username, caseId).isEmpty()) {
            auditService.record(username, "VIEW_REPORTS", "case:" + caseId, "DENIED");
            throw new NotFoundException("Case not found");
        }
        auditService.record(username, "VIEW_REPORTS", "case:" + caseId, "SUCCESS");

        // Clients only ever see APPROVED reports
        if (user.getRole() == Role.CLIENT) {
            return reportRepository.findAllByIncidentCaseIdAndApprovedTrueOrderByGeneratedAtDesc(caseId);
        }
        return reportRepository.findAllByIncidentCaseIdOrderByGeneratedAtDesc(caseId);
    }

    // The report only ever contains fields we choose to include (an allow-list).
    // Internal notes, evidence contents and account details are never added.
    private String buildContent(IncidentCase incident, List<RemediationAction> actions) {
        StringBuilder sb = new StringBuilder();
        sb.append("CASE SUMMARY REPORT\n");
        sb.append("Case ID: ").append(incident.getId()).append("\n");
        sb.append("Organisation: ").append(clean(incident.getOrganisation().getName(), 100)).append("\n");
        sb.append("Title: ").append(clean(incident.getTitle(), 120)).append("\n");
        sb.append("Category: ").append(incident.getCategory()).append("\n");
        sb.append("Severity: ").append(incident.getSeverity()).append("\n");
        sb.append("Status: ").append(incident.getStatus()).append("\n");
        sb.append("Reported: ").append(incident.getCreatedAt()).append("\n\n");
        sb.append("Description:\n").append(clean(incident.getDescription(), 1000)).append("\n\n");

        sb.append("Remediation actions:\n");
        if (actions.isEmpty()) {
            sb.append("None recorded.\n");
        } else {
            int number = 1;
            for (RemediationAction action : actions) {
                sb.append(number++).append(". ").append(clean(action.getDescription(), 500)).append("\n");
            }
        }
        sb.append("\nInternal notes and evidence files are not included in this report.\n");

        String result = sb.toString();
        return result.length() > MAX_REPORT_LENGTH ? result.substring(0, MAX_REPORT_LENGTH) : result;
    }

    // Strip control characters (including line breaks) and cap the length
    private String clean(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.replaceAll("\\p{Cntrl}", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }

    private User loadUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Not found"));
    }
}