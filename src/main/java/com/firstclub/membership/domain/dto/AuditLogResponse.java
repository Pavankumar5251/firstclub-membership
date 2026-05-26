package com.firstclub.membership.domain.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AuditLogResponse {

    private Long id;
    private String action;
    private Long fromPlanId;
    private Long toPlanId;
    private Long fromTierId;
    private Long toTierId;
    private LocalDateTime createdAt;
}