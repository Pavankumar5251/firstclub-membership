package com.firstclub.membership.domain.dto;

import com.firstclub.membership.domain.enumeration.PlanType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PlanResponse {
    private Long id;
    private PlanType type;
    private BigDecimal price;
    private Integer durationDays;
    private String description;
}