package com.firstclub.membership.service;

import com.firstclub.membership.domain.entity.MembershipTier;
import com.firstclub.membership.domain.entity.UserMembership;
import com.firstclub.membership.domain.entity.UserMetrics;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.UserMembershipRepository;
import com.firstclub.membership.repository.UserMetricsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TierEvaluationService {

    private static final int EVALUATION_PERIOD_DAYS = 30;

    private final UserMetricsRepository userMetricsRepository;
    private final MembershipTierRepository tierRepository;
    private final UserMembershipRepository userMembershipRepository;

    /**
     * Evaluates the user's current metrics and moves them to the best eligible tier (supports both upgrade and downgrade).*/
    @Transactional
    public boolean evaluateAndUpdateTier(Long userId) {
        Optional<UserMetrics> metricsOpt = userMetricsRepository.findById(userId);
        if (metricsOpt.isEmpty()) {
            log.warn("No metrics found for user {}", userId);
            return false;
        }

        UserMetrics metrics = metricsOpt.get();

        // Reset period if needed
        resetPeriodIfNeeded(metrics);

        Optional<UserMembership> membershipOpt = userMembershipRepository.findByUser_Id(userId);
        if (membershipOpt.isEmpty()) {
            log.warn("No membership found for user {}", userId);
            return false;
        }

        UserMembership membership = membershipOpt.get();
        MembershipTier currentTier = membership.getCurrentTier();

        List<MembershipTier> allTiers = tierRepository.findAllByOrderByLevelAsc();

        Optional<MembershipTier> bestEligibleTier = allTiers.stream()
                .filter(t -> isEligibleForTier(metrics, t))
                .max(Comparator.comparingInt(MembershipTier::getLevel));

        if (bestEligibleTier.isEmpty()) {
            return false;
        }

        MembershipTier targetTier = bestEligibleTier.get();

        if (!targetTier.getId().equals(currentTier.getId())) {
            // Tier needs to change (either upgrade or downgrade)
            int oldLevel = currentTier.getLevel();
            membership.setCurrentTier(targetTier);
            userMembershipRepository.save(membership);

            boolean isUpgrade = targetTier.getLevel() > oldLevel;
            String direction = isUpgrade ? "upgraded" : "downgraded";

            log.info("User {} {} from tier level {} ({}) to {} ({})",
                    userId, direction, oldLevel, currentTier.getName(),
                    targetTier.getLevel(), targetTier.getName());
            return true;
        }

        return false; // Already on the best eligible tier
    }

    private boolean isEligibleForTier(UserMetrics metrics, MembershipTier tier) {
        boolean ordersMet = metrics.getPeriodOrders() >= tier.getMinOrders();
        boolean spendMet = metrics.getPeriodSpend().compareTo(tier.getMinSpend()) >= 0;
        return ordersMet || spendMet;
    }

    /**
     * Resets the user's evaluation period if it has been more than 30 days
     * since the last reset.
     */
    private void resetPeriodIfNeeded(UserMetrics metrics) {
        LocalDate today = LocalDate.now();
        if (metrics.getPeriodStartDate() == null ||
                today.isAfter(metrics.getPeriodStartDate().plusDays(EVALUATION_PERIOD_DAYS))) {

            metrics.setPeriodStartDate(today);
            metrics.setPeriodOrders(0);
            metrics.setPeriodSpend(java.math.BigDecimal.ZERO);
            log.info("Resetting period metrics for user {}", metrics.getUserId());
        }
    }
}