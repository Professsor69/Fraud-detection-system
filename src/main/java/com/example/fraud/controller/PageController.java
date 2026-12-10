package com.example.fraud.controller;

import com.example.fraud.service.AuditLogService;
import com.example.fraud.service.TransactionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    private final AuditLogService auditLogService;
    private final TransactionService transactionService;

    public PageController(AuditLogService auditLogService, TransactionService transactionService) {
        this.auditLogService = auditLogService;
        this.transactionService = transactionService;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("appName", "FraudShield");
        model.addAttribute("encryptionStandard", "AES-256-GCM");
        return "index";
    }

    @GetMapping("/admin/audit-report")
    public String adminAuditReport(Model model) {
        model.addAttribute("summary", transactionService.getGlobalSummaryStats());
        model.addAttribute("metrics", transactionService.getMetrics());
        model.addAttribute("analytics", transactionService.getAnalytics());
        model.addAttribute("logs", auditLogService.getRecentLogs(null, null));
        model.addAttribute("transactions", transactionService.searchAdminTransactions(null, null, null, null));
        return "admin-audit";
    }
}
