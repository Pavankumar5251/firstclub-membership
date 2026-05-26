package com.firstclub.membership.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Request to subscribe a user to a membership plan (optionally with an initial tier).")
public class SubscribeRequest {

    @NotNull(message = "planId is required")
    @Schema(description = "ID of the membership plan to subscribe to", example = "1")
    private Long planId;

    @Schema(description = "Optional initial tier to assign (defaults to Silver if omitted)", example = "1")
    private Long initialTierId;
}