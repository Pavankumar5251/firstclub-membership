package com.firstclub.membership.controller;

import com.firstclub.membership.domain.dto.*;
import com.firstclub.membership.domain.entity.Benefit;
import com.firstclub.membership.domain.entity.MembershipPlan;
import com.firstclub.membership.domain.entity.MembershipTier;
import com.firstclub.membership.service.MembershipService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Membership", description = "Membership Plans, Tiers, Subscriptions & Configuration APIs")
public class MembershipController {

    private final MembershipService membershipService;

    @GetMapping("/plans")
    @Operation(summary = "Get all active membership plans")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of available membership plans"),
            @ApiResponse(responseCode = "500", description = "Unexpected server error", content = @Content)
    })
    public ResponseEntity<List<PlanResponse>> getAllPlans() {
        List<PlanResponse> plans = membershipService.getAllActivePlans().stream()
                .map(this::toPlanResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(plans);
    }

    @GetMapping("/tiers")
    @Operation(summary = "Get all membership tiers with benefits")
    public ResponseEntity<List<TierResponse>> getAllTiers() {
        List<TierResponse> tiers = membershipService.getAllTiers().stream()
                .map(this::toTierResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(tiers);
    }

    private PlanResponse toPlanResponse(MembershipPlan plan) {
        return PlanResponse.builder()
                .id(plan.getId())
                .type(plan.getType())
                .price(plan.getPrice())
                .durationDays(plan.getDurationDays())
                .description(plan.getDescription())
                .build();
    }

    private TierResponse toTierResponse(MembershipTier tier) {
        List<String> benefitNames = tier.getBenefits().stream()
                .map(Benefit::getName)
                .collect(Collectors.toList());

        return TierResponse.builder()
                .id(tier.getId())
                .name(tier.getName())
                .level(tier.getLevel())
                .minOrders(tier.getMinOrders())
                .minSpend(tier.getMinSpend())
                .evaluationPeriodDays(tier.getEvaluationPeriodDays())
                .description(tier.getDescription())
                .benefitNames(benefitNames)
                .build();
    }

    @GetMapping("/users/{userId}/membership")
    @Operation(summary = "Get current membership status for a user")
    public ResponseEntity<MembershipStatusResponse> getMembershipStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(membershipService.getCurrentMembership(userId));
    }

    @GetMapping("/users/{userId}/audit-logs")
    @Operation(summary = "Get audit history for a user",
            description = "Returns all audit events for the specified user, ordered by most recent first. " +
                    "Supports optional filtering by action type (e.g. SUBSCRIBE, AUTO_TIER_CHANGE, RECORD_PURCHASE).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of audit log entries"),
            @ApiResponse(responseCode = "404", description = "User not found (if strict checking is added later)", content = @Content)
    })
    public ResponseEntity<List<AuditLogResponse>> getAuditLogs(
            @Parameter(description = "ID of the user whose audit history is requested") @PathVariable Long userId,
            @Parameter(description = "Optional filter by action (e.g. SUBSCRIBE, CANCEL, AUTO_TIER_CHANGE, RECORD_PURCHASE)")
            @RequestParam(required = false) String action) {
        return ResponseEntity.ok(membershipService.getAuditLogsForUser(userId, action));
    }

    @PostMapping("/users/{userId}/subscribe")
    @Operation(summary = "Subscribe user to a membership plan (optionally choose starting tier)")
    public ResponseEntity<MembershipStatusResponse> subscribe(
            @PathVariable Long userId,
            @Valid @RequestBody SubscribeRequest request) {
        return ResponseEntity.ok(membershipService.subscribe(userId, request));
    }

    @PostMapping("/users/{userId}/cancel")
    @Operation(summary = "Cancel user's membership")
    public ResponseEntity<String> cancelMembership(@PathVariable Long userId) {
        membershipService.cancelMembership(userId);
        return ResponseEntity.ok("Membership cancelled successfully for user: " + userId);
    }

    @PostMapping("/users/{userId}/record-purchase")
    @Operation(summary = "Simulate a purchase (updates metrics + triggers tier evaluation)")
    public ResponseEntity<MembershipStatusResponse> recordPurchase(
            @PathVariable Long userId,
            @Valid @RequestBody RecordPurchaseRequest request) {
        return ResponseEntity.ok(membershipService.recordPurchase(userId, request));
    }

    @PostMapping("/users/{userId}/change-tier")
    @Operation(summary = "Manually change user's tier (for demo/admin use)")
    public ResponseEntity<MembershipStatusResponse> changeTier(
            @PathVariable Long userId,
            @Valid @RequestBody ChangeTierRequest request) {
        return ResponseEntity.ok(membershipService.changeTier(userId, request.getNewTierId()));
    }

    @PostMapping("/users/{userId}/change-membership")
    @Operation(summary = "Change plan and/or tier for a user (powerful manual override for demo/admin)")
    public ResponseEntity<MembershipStatusResponse> changeMembership(
            @PathVariable Long userId,
            @Valid @RequestBody ChangeMembershipRequest request) {
        return ResponseEntity.ok(membershipService.changeMembership(userId, request));
    }

    @GetMapping("/configurations/benefits")
    @Operation(summary = "Get current benefits + tier configuration",
            description = "Returns the full current state of all benefits and how they are assigned to tiers. Useful for inspecting the live configuration.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Current benefits configuration"),
            @ApiResponse(responseCode = "500", description = "Unexpected error", content = @Content)
    })
    public ResponseEntity<BenefitsConfigRequest> getBenefitsConfiguration() {
        return ResponseEntity.ok(membershipService.getBenefitsConfiguration());
    }

    @PostMapping("/configurations/benefits")
    @PutMapping("/configurations/benefits")
    @Operation(summary = "Apply full benefits + tier configuration",
            description = "Replaces the entire benefits and tier assignment configuration in a single call. This is the recommended way to manage configuration at runtime.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Configuration applied successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid configuration payload", content = @Content),
            @ApiResponse(responseCode = "500", description = "Unexpected error", content = @Content)
    })
    public ResponseEntity<Void> applyBenefitsConfiguration(
            @Valid @RequestBody BenefitsConfigRequest request) {
        membershipService.applyBenefitsConfiguration(request);
        return ResponseEntity.ok().build();
    }
}