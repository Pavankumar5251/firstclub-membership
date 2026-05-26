package com.firstclub.membership.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_metrics")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserMetrics {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "total_orders")
    private Integer totalOrders = 0;

    @Column(name = "total_spend", precision = 12, scale = 2)
    private BigDecimal totalSpend = BigDecimal.ZERO;

    @Column(name = "period_start_date")
    private LocalDate periodStartDate;

    @Column(name = "period_orders")
    private Integer periodOrders = 0;

    @Column(name = "period_spend", precision = 12, scale = 2)
    private BigDecimal periodSpend = BigDecimal.ZERO;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @Version
    private Long version; // For optimistic locking during concurrent updates

    /**
     * Ensures numeric fields are never null after loading from the database.
     * This protects against legacy data or rows created without proper initialization.
     */
    @PostLoad
    protected void initializeDefaults() {
        if (this.totalOrders == null) this.totalOrders = 0;
        if (this.periodOrders == null) this.periodOrders = 0;
        if (this.totalSpend == null) this.totalSpend = BigDecimal.ZERO;
        if (this.periodSpend == null) this.periodSpend = BigDecimal.ZERO;
    }

    public Integer getTotalOrders() {
        return totalOrders != null ? totalOrders : 0;
    }

    public Integer getPeriodOrders() {
        return periodOrders != null ? periodOrders : 0;
    }

    public BigDecimal getTotalSpend() {
        return totalSpend != null ? totalSpend : BigDecimal.ZERO;
    }

    public BigDecimal getPeriodSpend() {
        return periodSpend != null ? periodSpend : BigDecimal.ZERO;
    }
}