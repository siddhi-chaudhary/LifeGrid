package com.lifegrid.controller;

import com.lifegrid.dto.AnalyticsDtos;
import com.lifegrid.security.LifeGridUserDetails;
import com.lifegrid.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analytics;

    public AnalyticsController(AnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping
    public AnalyticsDtos.Response analytics(@AuthenticationPrincipal LifeGridUserDetails me,
                                            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate today) {
        return analytics.analytics(me.getId(), ApiDates.orCurrent(month), ApiDates.orToday(today));
    }
}
