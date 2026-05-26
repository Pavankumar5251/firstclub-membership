package com.firstclub.membership.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Schema(description = "Full benefits and tier assignment configuration. Used by the powerful single-API configuration endpoint.")
public class BenefitsConfigRequest {

    @NotNull
    @Valid
    @Schema(description = "List of all benefits to create or update", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<BenefitConfigItem> benefits;

    @NotNull
    @Schema(
        description = "Mapping of tier name to the list of benefit names that should be assigned to it. " +
                      "This completely replaces the current tier-to-benefit assignments.",
        example = "{\"SILVER\": [\"Free Delivery\", \"5% Extra Discount\"], \"GOLD\": [\"Free Delivery\", \"10% Extra Discount\"]}"
    )
    private Map<String, List<String>> tierBenefits;
}
