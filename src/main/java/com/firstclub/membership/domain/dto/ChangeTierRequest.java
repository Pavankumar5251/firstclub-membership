package com.firstclub.membership.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Request body for manually changing a user's tier (demo/admin use).")
public class ChangeTierRequest {

    @NotNull(message = "newTierId is required")
    @Schema(description = "ID of the tier to assign to the user", example = "2")
    private Long newTierId;
}