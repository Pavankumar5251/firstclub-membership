package com.firstclub.membership.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BenefitConfigItem {

    @NotBlank
    private String type;

    @NotBlank
    private String name;

    private String description;

    private BigDecimal value;

    private String configJson;
}
