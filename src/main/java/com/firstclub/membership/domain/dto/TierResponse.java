package com.firstclub.membership.domain.dto;

import com.firstclub.membership.domain.enumeration.TierName;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class TierResponse {
    private Long id;
    private TierName name;
    private Integer level;
    private Integer minOrders;
    private BigDecimal minSpend;
    private Integer evaluationPeriodDays;
    private String description;
    private List<String> benefitNames;
}