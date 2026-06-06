package com.portfolio.controller;

import com.portfolio.dto.response.PortfolioReportResponse;
import com.portfolio.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Relatórios", description = "Relatórios consolidados do portfólio")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/portfolio")
    @Operation(summary = "Relatório resumido do portfólio (contagens, orçamento, duração média e membros únicos)")
    public PortfolioReportResponse portfolioReport() {
        return reportService.generateReport();
    }
}
