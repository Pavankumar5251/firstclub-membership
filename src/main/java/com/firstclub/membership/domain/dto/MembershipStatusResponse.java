package com.firstclub.membership.domain.dto;

import com.firstclub.membership.domain.enumeration.MembershipStatus;
import com.firstclub.membership.domain.enumeration.PlanType;
import com.firstclub.membership.domain.enumeration.TierName;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class MembershipStatusResponse {

    private Long membershipId;
    private Long userId;

    // Plan Info
    private Long planId;
    private PlanType planType;
    private BigDecimal planPrice;
    private Integer durationDays;

    // Tier Info
    private Long tierId;
    private TierName tierName;
    private Integer tierLevel;
    private List<String> benefits;

    // Membership Status
    private MembershipStatus status;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Long daysRemaining;
    private Boolean autoRenew;

    private String message;
}