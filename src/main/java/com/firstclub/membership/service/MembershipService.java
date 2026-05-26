package com.firstclub.membership.service;

import com.firstclub.membership.domain.dto.AuditLogResponse;
import com.firstclub.membership.domain.dto.BenefitConfigItem;
import com.firstclub.membership.domain.dto.BenefitsConfigRequest;
import com.firstclub.membership.domain.dto.ChangeMembershipRequest;
import com.firstclub.membership.domain.dto.MembershipStatusResponse;
import com.firstclub.membership.domain.dto.RecordPurchaseRequest;
import com.firstclub.membership.domain.dto.SubscribeRequest;
import com.firstclub.membership.domain.entity.*;
import com.firstclub.membership.domain.enumeration.BenefitType;
import com.firstclub.membership.domain.enumeration.MembershipStatus;
import com.firstclub.membership.domain.enumeration.TierName;
import com.firstclub.membership.exception.ResourceNotFoundException;
import com.firstclub.membership.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MembershipService {

    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;
    private final UserMembershipRepository userMembershipRepository;
    private final UserMetricsRepository userMetricsRepository;
    private final UserRepository userRepository;
    private final TierEvaluationService tierEvaluationService;
    private final AuditLogRepository auditLogRepository;
    private final BenefitRepository benefitRepository;

    // ==================== READ ====================

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogsForUser(Long userId, String action) {
        List<AuditLog> logs;

        if (action != null && !action.isBlank()) {
            logs = auditLogRepository.findByUserIdAndActionOrderByCreatedAtDesc(userId, action.toUpperCase());
        } else {
            logs = auditLogRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }

        return logs.stream()
                .map(log -> AuditLogResponse.builder()
                        .id(log.getId())
                        .action(log.getAction())
                        .fromPlanId(log.getFromPlanId())
                        .toPlanId(log.getToPlanId())
                        .fromTierId(log.getFromTierId())
                        .toTierId(log.getToTierId())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MembershipPlan> getAllActivePlans() {
        return planRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<MembershipTier> getAllTiers() {
        return tierRepository.findAllByOrderByLevelAsc();
    }

    @Transactional(readOnly = true)
    public MembershipStatusResponse getCurrentMembership(Long userId) {
        UserMembership membership = userMembershipRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No active membership found for user: " + userId));

        MembershipPlan plan = membership.getPlan();
        MembershipTier tier = membership.getCurrentTier();

        List<String> benefitNames = tier.getBenefits().stream()
                .map(Benefit::getName)
                .collect(Collectors.toList());

        long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(LocalDateTime.now(), membership.getEndDate());

        return MembershipStatusResponse.builder()
                .membershipId(membership.getId())
                .userId(userId)
                .planId(plan.getId())
                .planType(plan.getType())
                .planPrice(plan.getPrice())
                .durationDays(plan.getDurationDays())
                .tierId(tier.getId())
                .tierName(tier.getName())
                .tierLevel(tier.getLevel())
                .benefits(benefitNames)
                .status(membership.getStatus())
                .startDate(membership.getStartDate())
                .endDate(membership.getEndDate())
                .daysRemaining(Math.max(0, daysRemaining))
                .autoRenew(membership.getAutoRenew())
                .message("Membership is " + membership.getStatus())
                .build();
    }

    // ==================== SUBSCRIBE ====================

    @Transactional
    public MembershipStatusResponse subscribe(Long userId, SubscribeRequest request) {
        User user = userRepository.findById(userId)
                .orElseGet(() -> createDemoUser(userId));

        MembershipPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found with id: " + request.getPlanId()));

        // Default to Silver if tier not provided
        MembershipTier tier;
        if (request.getInitialTierId() != null) {
            tier = tierRepository.findById(request.getInitialTierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tier not found"));
        } else {
            tier = tierRepository.findByName(TierName.SILVER)
                    .orElseThrow(() -> new ResourceNotFoundException("Default Silver tier not found"));
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endDate = now.plusDays(plan.getDurationDays());

        UserMembership existing = userMembershipRepository.findByUser_Id(userId).orElse(null);

        UserMembership membership;
        if (existing != null) {
            existing.setPlan(plan);
            existing.setCurrentTier(tier);
            existing.setStartDate(now);
            existing.setEndDate(endDate);
            existing.setStatus(MembershipStatus.ACTIVE);
            existing.setAutoRenew(true);
            membership = existing;
            log.info("Updated membership for user {} to plan {}", userId, plan.getType());
        } else {
            membership = UserMembership.builder()
                    .user(user)
                    .plan(plan)
                    .currentTier(tier)
                    .startDate(now)
                    .endDate(endDate)
                    .status(MembershipStatus.ACTIVE)
                    .autoRenew(true)
                    .build();
            log.info("Created new membership for user {} with plan {}", userId, plan.getType());
        }

        UserMembership savedMembership = userMembershipRepository.save(membership);

        auditLogRepository.save(AuditLog.builder()
                .userId(userId)
                .action("SUBSCRIBE")
                .toPlanId(plan.getId())
                .toTierId(tier.getId())
                .build());

        userMetricsRepository.findById(userId).orElseGet(() -> {
            UserMetrics metrics = UserMetrics.builder()
                    .userId(userId)
                    .periodStartDate(java.time.LocalDate.now())
                    .build();
            return userMetricsRepository.save(metrics);
        });

        return buildMembershipResponse(savedMembership, plan, tier);
    }

    // ==================== CANCEL ====================

    @Transactional
    public void cancelMembership(Long userId) {
        UserMembership membership = userMembershipRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No membership found for user: " + userId));

        membership.setStatus(MembershipStatus.CANCELLED);
        membership.setAutoRenew(false);
        userMembershipRepository.save(membership);

        auditLogRepository.save(AuditLog.builder()
                .userId(userId)
                .action("CANCEL")
                .fromPlanId(membership.getPlan().getId())
                .fromTierId(membership.getCurrentTier().getId())
                .build());

        log.info("Membership cancelled for user {}", userId);
    }

    // ==================== Helper Methods ====================

    private User createDemoUser(Long userId) {
        User user = User.builder()
                .id(userId)
                .name("Demo User " + userId)
                .email("user" + userId + "@firstclub.com")
                .build();
        return userRepository.save(user);
    }

    private MembershipStatusResponse buildMembershipResponse(UserMembership membership, MembershipPlan plan, MembershipTier tier) {
        List<String> benefitNames = tier.getBenefits().stream()
                .map(Benefit::getName)
                .collect(Collectors.toList());

        long daysRemaining = java.time.temporal.ChronoUnit.DAYS.between(LocalDateTime.now(), membership.getEndDate());

        return MembershipStatusResponse.builder()
                .membershipId(membership.getId())
                .userId(membership.getUser().getId())
                .planId(plan.getId())
                .planType(plan.getType())
                .planPrice(plan.getPrice())
                .durationDays(plan.getDurationDays())
                .tierId(tier.getId())
                .tierName(tier.getName())
                .tierLevel(tier.getLevel())
                .benefits(benefitNames)
                .status(membership.getStatus())
                .startDate(membership.getStartDate())
                .endDate(membership.getEndDate())
                .daysRemaining(Math.max(0, daysRemaining))
                .autoRenew(membership.getAutoRenew())
                .message("Membership is now " + membership.getStatus())
                .build();
    }


    @Transactional
    public MembershipStatusResponse recordPurchase(Long userId, RecordPurchaseRequest request) {

        userMembershipRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No membership found for user: " + userId));

        UserMetrics metrics = userMetricsRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> {
                    UserMetrics newMetrics = UserMetrics.builder()
                            .userId(userId)
                            .periodStartDate(LocalDate.now())
                            .totalOrders(0)
                            .periodOrders(0)
                            .totalSpend(BigDecimal.ZERO)
                            .periodSpend(BigDecimal.ZERO)
                            .build();
                    return userMetricsRepository.save(newMetrics);
                });

        if (metrics.getPeriodStartDate() == null ||
                LocalDate.now().isAfter(metrics.getPeriodStartDate().plusDays(30))) {
            metrics.setPeriodStartDate(LocalDate.now());
            metrics.setPeriodOrders(0);
            metrics.setPeriodSpend(BigDecimal.ZERO);
        }

        metrics.setTotalOrders(metrics.getTotalOrders() + 1);
        metrics.setTotalSpend(metrics.getTotalSpend().add(request.getOrderAmount()));
        metrics.setPeriodOrders(metrics.getPeriodOrders() + 1);
        metrics.setPeriodSpend(metrics.getPeriodSpend().add(request.getOrderAmount()));
        metrics.setLastUpdated(LocalDateTime.now());

        userMetricsRepository.save(metrics);

        auditLogRepository.save(AuditLog.builder()
                .userId(userId)
                .action("RECORD_PURCHASE")
                .build());

        log.info("Recorded purchase of {} for user {}. Period orders: {}, Period spend: {}",
                request.getOrderAmount(), userId, metrics.getPeriodOrders(), metrics.getPeriodSpend());

        // Trigger automatic tier evaluation
        Long beforeTierId = userMembershipRepository.findByUser_Id(userId)
                .map(m -> m.getCurrentTier().getId())
                .orElse(null);

        boolean tierChanged = tierEvaluationService.evaluateAndUpdateTier(userId);

        if (tierChanged && beforeTierId != null) {
            userMembershipRepository.findByUser_Id(userId).ifPresent(afterMembership -> {
                Long afterTierId = afterMembership.getCurrentTier().getId();
                if (!beforeTierId.equals(afterTierId)) {
                    auditLogRepository.save(AuditLog.builder()
                            .userId(userId)
                            .action("AUTO_TIER_CHANGE")
                            .fromTierId(beforeTierId)
                            .toTierId(afterTierId)
                            .build());
                }
            });
            log.info("Tier was changed after purchase for user {}", userId);
        }

        // Only return membership status if the user has an active membership.
        // Record-purchase can be called independently to build metrics before subscribing.
        if (userMembershipRepository.findByUser_Id(userId).isPresent()) {
            return getCurrentMembership(userId);
        }

        throw new ResourceNotFoundException(
            "Purchase recorded successfully for user " + userId +
            ". No active membership found — subscribe to a plan first to view tier status.");

    }

    @Transactional
    public MembershipStatusResponse changeTier(Long userId, Long newTierId) {
        UserMembership membership = userMembershipRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No membership found for user: " + userId));

        MembershipTier newTier = tierRepository.findById(newTierId)
                .orElseThrow(() -> new ResourceNotFoundException("Tier not found with id: " + newTierId));

        int currentLevel = membership.getCurrentTier().getLevel();
        int targetLevel = newTier.getLevel();

        if (!newTier.getId().equals(membership.getCurrentTier().getId())) {
            if (Math.abs(targetLevel - currentLevel) > 1) {
                throw new IllegalArgumentException(
                        "Invalid tier jump from level " + currentLevel + " to " + targetLevel +
                        ". Use the /change-membership endpoint with force=true to allow non-adjacent changes.");
            }

            membership.setCurrentTier(newTier);
            userMembershipRepository.save(membership);

            auditLogRepository.save(AuditLog.builder()
                    .userId(userId)
                    .action("MANUAL_TIER_CHANGE")
                    .fromTierId(membership.getCurrentTier().getId())
                    .toTierId(newTier.getId())
                    .build());

            log.info("Manually changed tier for user {} to {}", userId, newTier.getName());
        }

        return getCurrentMembership(userId);
    }

    @Transactional
    public MembershipStatusResponse changeMembership(Long userId, ChangeMembershipRequest request) {
        if (request.getNewPlanId() == null && request.getNewTierId() == null) {
            throw new IllegalArgumentException("At least one of newPlanId or newTierId must be provided");
        }

        UserMembership membership = userMembershipRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No membership found for user: " + userId));

        boolean changed = false;

        Long oldPlanId = membership.getPlan().getId();
        Long oldTierId = membership.getCurrentTier().getId();

        // Change Plan if requested
        if (request.getNewPlanId() != null) {
            MembershipPlan newPlan = planRepository.findById(request.getNewPlanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Plan not found with id: " + request.getNewPlanId()));

            if (!newPlan.getId().equals(membership.getPlan().getId())) {
                membership.setPlan(newPlan);
                changed = true;
                log.info("Manually changed plan for user {} to {}", userId, newPlan.getType());
            }
        }

        // Change Tier if requested
        if (request.getNewTierId() != null) {
            MembershipTier newTier = tierRepository.findById(request.getNewTierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tier not found with id: " + request.getNewTierId()));

            int currentLevel = membership.getCurrentTier().getLevel();
            int targetLevel = newTier.getLevel();

            if (!newTier.getId().equals(membership.getCurrentTier().getId())) {
                if (!request.isForce() && Math.abs(targetLevel - currentLevel) > 1) {
                    throw new IllegalArgumentException(
                            "Invalid tier jump from level " + currentLevel + " to " + targetLevel +
                            ". Use force=true to allow non-adjacent changes.");
                }

                membership.setCurrentTier(newTier);
                changed = true;
                log.info("Manually changed tier for user {} to {} (force={})", userId, newTier.getName(), request.isForce());
            }
        }

        if (changed) {
            userMembershipRepository.save(membership);

            auditLogRepository.save(AuditLog.builder()
                    .userId(userId)
                    .action("MANUAL_MEMBERSHIP_CHANGE")
                    .fromPlanId(oldPlanId)
                    .toPlanId(membership.getPlan().getId())
                    .fromTierId(oldTierId)
                    .toTierId(membership.getCurrentTier().getId())
                    .build());
        }

        return getCurrentMembership(userId);
    }

    // ==================== Benefits Configuration ====================

    @Transactional(readOnly = true)
    public BenefitsConfigRequest getBenefitsConfiguration() {
        List<Benefit> allBenefits = benefitRepository.findAll();

        List<BenefitConfigItem> benefitItems = allBenefits.stream()
                .map(b -> {
                    BenefitConfigItem item = new BenefitConfigItem();
                    item.setType(b.getType() != null ? b.getType().name() : null);
                    item.setName(b.getName());
                    item.setDescription(b.getDescription());
                    item.setValue(b.getValue());
                    item.setConfigJson(b.getConfigJson());
                    return item;
                })
                .toList();

        Map<String, List<String>> tierBenefitsMap = new HashMap<>();

        List<MembershipTier> allTiers = tierRepository.findAll();
        for (MembershipTier tier : allTiers) {
            List<String> benefitNames = tier.getBenefits().stream()
                    .map(Benefit::getName)
                    .toList();
            tierBenefitsMap.put(tier.getName().name(), benefitNames);
        }

        BenefitsConfigRequest response = new BenefitsConfigRequest();
        response.setBenefits(benefitItems);
        response.setTierBenefits(tierBenefitsMap);
        return response;
    }

    @Transactional
    public void applyBenefitsConfiguration(BenefitsConfigRequest request) {
        Map<String, Benefit> benefitByName = new HashMap<>();

        for (BenefitConfigItem item : request.getBenefits()) {
            BenefitType type = null;
            try {
                if (item.getType() != null) {
                    type = BenefitType.valueOf(item.getType());
                }
            } catch (IllegalArgumentException ignored) {}

            Benefit benefit = benefitRepository.findByName(item.getName())
                    .orElseGet(Benefit::new);

            benefit.setType(type);
            benefit.setName(item.getName());
            benefit.setDescription(item.getDescription());
            benefit.setValue(item.getValue());
            benefit.setConfigJson(item.getConfigJson());

            benefitRepository.save(benefit);
            benefitByName.put(item.getName(), benefit);
        }

        //  Re-assign benefits to tiers
        for (Map.Entry<String, List<String>> entry : request.getTierBenefits().entrySet()) {
            String tierNameStr = entry.getKey();
            List<String> benefitNames = entry.getValue();

            TierName tierName;
            try {
                tierName = TierName.valueOf(tierNameStr);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Unknown tier name: " + tierNameStr);
            }

            MembershipTier tier = tierRepository.findByName(tierName)
                    .orElseThrow(() -> new ResourceNotFoundException("Tier not found: " + tierNameStr));

            // Clear existing benefits for this tier
            tier.getBenefits().clear();

            for (String benefitName : benefitNames) {
                Benefit benefit = benefitByName.get(benefitName);
                if (benefit == null) {
                    // Try to load from DB if it wasn't in this request
                    benefit = benefitRepository.findByName(benefitName)
                            .orElseThrow(() -> new ResourceNotFoundException("Benefit not found: " + benefitName));
                }
                tier.getBenefits().add(benefit);
            }

            tierRepository.save(tier);
        }

        auditLogRepository.save(AuditLog.builder()
                .userId(0L) // system / admin change
                .action("BENEFITS_CONFIGURATION_APPLIED")
                .build());

        log.info("Benefits configuration applied via single API");
    }
}