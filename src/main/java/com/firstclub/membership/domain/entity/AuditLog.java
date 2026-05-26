package com.firstclub.membership.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String action; // SUBSCRIBE, CANCEL, CHANGE_PLAN, CHANGE_TIER, MANUAL_TIER_CHANGE, etc.

    @Column(name = "from_plan_id")
    private Long fromPlanId;

    @Column(name = "to_plan_id")
    private Long toPlanId;

    @Column(name = "from_tier_id")
    private Long fromTierId;

    @Column(name = "to_tier_id")
    private Long toTierId;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
