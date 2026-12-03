package com.northbridge.casevault.controller;

import com.northbridge.casevault.exception.InvalidTransitionException;
import com.northbridge.casevault.service.ReportService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/cases/{id}/reports")
    public String list(@PathVariable Long id, Authentication authentication, Model model) {
        boolean isManager = hasRole(authentication, "ROLE_CASE_MANAGER");
        boolean isAnalyst = hasRole(authentication, "ROLE_ANALYST");

        model.addAttribute("caseId", id);
        model.addAttribute("reports", reportService.listReports(authentication.getName(), id));
        // These flags only decide what to SHOW. The service enforces the rules.
        model.addAttribute("canGenerate", isManager || isAnalyst);
        model.addAttribute("canApprove", isManager);
        return "reports";
    }

    @PostMapping("/cases/{id}/reports")
    public String generate(@PathVariable Long id,
                           Authentication authentication,
                           RedirectAttributes redirectAttributes) {
        reportService.generate(authentication.getName(), id);
        redirectAttributes.addFlashAttribute("message", "Draft report generated.");
        return "redirect:/cases/" + id + "/reports";
    }

    @PostMapping("/cases/{caseId}/reports/{reportId}/approve")
    public String approve(@PathVariable Long caseId,
                          @PathVariable Long reportId,
                          Authentication authentication,
                          RedirectAttributes redirectAttributes) {
        try {
            reportService.approve(authentication.getName(), caseId, reportId);
            redirectAttributes.addFlashAttribute("message", "Report approved.");
        } catch (InvalidTransitionException e) {
            redirectAttributes.addFlashAttribute("error", "That report is already approved.");
        }
        return "redirect:/cases/" + caseId + "/reports";
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(role));
    }
}