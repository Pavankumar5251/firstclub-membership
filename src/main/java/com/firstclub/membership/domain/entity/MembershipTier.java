package com.firstclub.membership.domain.entity;

import com.firstclub.membership.domain.enumeration.TierName;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "membership_tiers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MembershipTier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true, length = 30)
    private TierName name;

    @Column(nullable = false)
    private Integer level; // 1=Silver, 2=Gold, 3=Platinum

    @Column(name = "min_orders")
    private Integer minOrders = 0;

    @Column(name = "min_spend", precision = 12, scale = 2)
    private BigDecimal minSpend = BigDecimal.ZERO;

    @Column(name = "evaluation_period_days")
    private Integer evaluationPeriodDays = 30;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "tier_benefits",
        joinColumns = @JoinColumn(name = "tier_id"),
        inverseJoinColumns = @JoinColumn(name = "benefit_id")
    )
    @Builder.Default
    private Set<Benefit> benefits = new HashSet<>();

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}