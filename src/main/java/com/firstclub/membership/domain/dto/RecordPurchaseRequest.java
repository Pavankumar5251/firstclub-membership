package com.firstclub.membership.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class RecordPurchaseRequest {

    @NotNull
    @DecimalMin("0.01")
    private BigDecimal orderAmount;
}