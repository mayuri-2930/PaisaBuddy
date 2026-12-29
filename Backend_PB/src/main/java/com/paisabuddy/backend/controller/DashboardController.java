package com.paisabuddy.backend.controller;

import com.paisabuddy.backend.dto.DashboardResponse;
import com.paisabuddy.backend.dto.DashboardAnalyticsResponse;
import com.paisabuddy.backend.dto.FinancialInsightResponse;
import com.paisabuddy.backend.service.DashboardAnalyticsService;
import com.paisabuddy.backend.service.DashboardService;
import com.paisabuddy.backend.service.MoneyInsightService;
import com.paisabuddy.backend.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final DashboardAnalyticsService analyticsService;
    private final MoneyInsightService insightService;
    private final UserService userService;

    public DashboardController(DashboardService dashboardService, DashboardAnalyticsService analyticsService,
                               MoneyInsightService insightService, UserService userService) {
        this.dashboardService = dashboardService;
        this.analyticsService = analyticsService;
        this.insightService = insightService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard(userService.getCurrentUser()));
    }

    @GetMapping("/analytics")
    public ResponseEntity<DashboardAnalyticsResponse> getAnalytics() {
        return ResponseEntity.ok(analyticsService.getAnalytics(userService.getCurrentUser()));
    }

    @GetMapping("/insights")
    public ResponseEntity<java.util.List<FinancialInsightResponse>> getInsights() {
        return ResponseEntity.ok(insightService.getInsights(userService.getCurrentUser()));
    }
}
