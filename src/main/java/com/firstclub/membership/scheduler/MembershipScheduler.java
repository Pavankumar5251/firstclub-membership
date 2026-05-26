package com.firstclub.membership.scheduler;

import com.firstclub.membership.domain.entity.UserMembership;
import com.firstclub.membership.domain.enumeration.MembershipStatus;
import com.firstclub.membership.repository.UserMembershipRepository;
import com.firstclub.membership.service.TierEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class MembershipScheduler {

    private final UserMembershipRepository userMembershipRepository;
    private final TierEvaluationService tierEvaluationService;

    /**
     * Runs every day at 2 AM to re-evaluate tiers for all active members.
     * This acts as a safety net in case real-time evaluation during purchase misses something.
     */
    @Scheduled(cron = "0 0 2 * * ?") // Every day at 02:00 AM
    @Transactional
    public void reEvaluateAllActiveTiers() {
        log.info("Starting scheduled tier re-evaluation for all active members...");

        List<UserMembership> activeMemberships = userMembershipRepository.findAll().stream()
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .toList();

        int upgradedCount = 0;

        for (UserMembership membership : activeMemberships) {
            boolean upgraded = tierEvaluationService.evaluateAndUpdateTier(membership.getUser().getId());
            if (upgraded) {
                upgradedCount++;
            }
        }

        log.info("Scheduled tier re-evaluation completed. Total members checked: {}, Upgraded: {}",
                activeMemberships.size(), upgradedCount);

        // Audit the scheduled run
        // Note: We log one entry per scheduled run for visibility (could be per user if needed)
        if (!activeMemberships.isEmpty()) {
            // For simplicity we don't create per-user audit here to avoid noise.
            // Individual tier changes are already audited in TierEvaluationService / MembershipService.
        }
    }

    /**
     * Runs every hour to mark expired memberships.
     */
    @Scheduled(cron = "0 0 * * * ?") // Every hour
    @Transactional
    public void markExpiredMemberships() {
        log.info("Checking for expired memberships...");

        LocalDateTime now = LocalDateTime.now();

        List<UserMembership> activeMemberships = userMembershipRepository.findAll().stream()
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .filter(m -> m.getEndDate().isBefore(now))
                .toList();

        for (UserMembership membership : activeMemberships) {
            membership.setStatus(MembershipStatus.EXPIRED);
            membership.setAutoRenew(false);
            userMembershipRepository.save(membership);
            log.info("Marked membership {} as EXPIRED for user {}", membership.getId(), membership.getUser().getId());
        }

        if (!activeMemberships.isEmpty()) {
            log.info("Total memberships marked as expired: {}", activeMemberships.size());
        }
    }
}