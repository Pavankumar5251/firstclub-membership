package com.firstclub.membership.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;

@Data
@Schema(description = "Request to manually change a user's plan and/or tier. Use the 'force' flag to allow non-adjacent tier jumps.")
public class ChangeMembershipRequest {

    @Schema(description = "New plan to assign (optional if only changing tier)", example = "2")
    private Long newPlanId;

    @Schema(description = "New tier to assign (optional if only changing plan)", example = "3")
    private Long newTierId;

    @Schema(
        description = "Set to true to allow jumping to any tier (e.g. Silver → Platinum). " +
                      "When false (default), only adjacent tier changes are permitted.",
        example = "false"
    )
    private boolean force = false;

    @AssertTrue(message = "At least one of newPlanId or newTierId must be provided")
    public boolean isAtLeastOneFieldProvided() {
        return newPlanId != null || newTierId != null;
    }
}