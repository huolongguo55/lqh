package com.campusmedical.module.healthmetric.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

public final class HealthMetricDtos {

    private HealthMetricDtos() {
    }

    @Data
    @NoArgsConstructor
    public static class CreateRequest {

        @NotNull
        @DecimalMin("100")
        @DecimalMax("250")
        private Double height;

        @NotNull
        @DecimalMin("30")
        @DecimalMax("200")
        private Double weight;
    }

    @Data
    @NoArgsConstructor
    public static class Item {

        private String id;
        private Long studentId;
        private Double height;
        private Double weight;
        private Double bmi;
        private LocalDateTime recordedAt;
    }

    @Data
    @NoArgsConstructor
    public static class ListResponse {

        private List<Item> items = new ArrayList<Item>();
        private long total;
        private int page;
        private int pageSize;
        private int totalPages;
    }
}
