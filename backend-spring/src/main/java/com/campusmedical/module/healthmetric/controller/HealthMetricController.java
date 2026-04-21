package com.campusmedical.module.healthmetric.controller;

import com.campusmedical.common.api.ApiResponse;
import com.campusmedical.module.healthmetric.dto.HealthMetricDtos;
import com.campusmedical.module.healthmetric.service.HealthMetricService;
import com.campusmedical.security.CurrentUserService;
import java.time.LocalDate;
import javax.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health-metrics")
public class HealthMetricController {

    private final HealthMetricService healthMetricService;
    private final CurrentUserService currentUserService;

    public HealthMetricController(HealthMetricService healthMetricService, CurrentUserService currentUserService) {
        this.healthMetricService = healthMetricService;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/mine")
    public ApiResponse<HealthMetricDtos.ListResponse> mine(
        @RequestParam(value = "date_from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
        @RequestParam(value = "date_to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
        @RequestParam(value = "page", required = false) Integer page,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        Long currentUserId = currentUserService.requireRoles("student").getId();
        return ApiResponse.success(healthMetricService.listMine(currentUserId, dateFrom, dateTo, page, pageSize));
    }

    @PostMapping("/mine")
    public ApiResponse<HealthMetricDtos.Item> createMine(@Valid @RequestBody HealthMetricDtos.CreateRequest request) {
        Long currentUserId = currentUserService.requireRoles("student").getId();
        return ApiResponse.success(healthMetricService.createMine(currentUserId, request));
    }
}
