package com.firstclub.membership.config;

import com.firstclub.membership.domain.entity.Benefit;
import com.firstclub.membership.domain.entity.MembershipPlan;
import com.firstclub.membership.domain.entity.MembershipTier;
import com.firstclub.membership.domain.entity.User;
import com.firstclub.membership.domain.enumeration.BenefitType;
import com.firstclub.membership.domain.enumeration.PlanType;
import com.firstclub.membership.domain.enumeration.TierName;
import com.firstclub.membership.repository.BenefitRepository;
import com.firstclub.membership.repository.MembershipPlanRepository;
import com.firstclub.membership.repository.MembershipTierRepository;
import com.firstclub.membership.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final MembershipPlanRepository planRepository;
    private final MembershipTierRepository tierRepository;
    private final BenefitRepository benefitRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Seeding initial data for FirstClub Membership...");

        // === Benefits (idempotent by name) ===
        List<Benefit> seededBenefits = seedBenefitsIfMissing();

        // === Plans (idempotent by type) ===
        seedPlansIfMissing();

        // === Tiers (idempotent by name) - must run after benefits ===
        seedTiersIfMissing(seededBenefits);

        // === Sample User (idempotent by email) ===
        seedSampleUserIfMissing();

        log.info("✅ Data seeding completed (or already present).");
    }

    private List<Benefit> seedBenefitsIfMissing() {
        List<Benefit> result = new ArrayList<>();
        List<Benefit> toCreate = new ArrayList<>();

        // Define desired benefits (order matters for tier wiring later)
        Benefit freeDelivery = createBenefitIfMissing(
                BenefitType.FREE_DELIVERY, "Free Delivery",
                "Free delivery on eligible orders", null,
                "{\"minOrderValue\": 499}", result, toCreate);

        Benefit percent5 = createBenefitIfMissing(
                BenefitType.FIVE_PERCENT_DISCOUNT, "5% Extra Discount",
                "Extra 5% discount on selected categories", new BigDecimal("5.00"),
                "{\"categories\": [\"fashion\", \"electronics\"]}", result, toCreate);

        Benefit percent10 = createBenefitIfMissing(
                BenefitType.TEN_PERCENT_DISCOUNT, "10% Extra Discount",
                "Extra 10% discount on selected categories", new BigDecimal("10.00"),
                "{\"categories\": [\"fashion\", \"electronics\", \"beauty\"]}", result, toCreate);

        Benefit percent15 = createBenefitIfMissing(
                BenefitType.FIFTEEN_PERCENT_DISCOUNT, "15% Extra Discount",
                "Extra 15% discount on selected categories (Platinum exclusive)", new BigDecimal("15.00"),
                "{\"categories\": [\"fashion\", \"electronics\", \"beauty\", \"luxury\"]}", result, toCreate);

        Benefit earlyAccess = createBenefitIfMissing(
                BenefitType.EARLY_ACCESS, "Early Access to Sales",
                "Get early access to sales and new launches", null,
                null, result, toCreate);

        Benefit prioritySupport = createBenefitIfMissing(
                BenefitType.PRIORITY_SUPPORT, "Priority Support",
                "Priority customer support for premium members", null,
                null, result, toCreate);

        if (!toCreate.isEmpty()) {
            benefitRepository.saveAll(toCreate);
            log.info("   Created {} new benefits.", toCreate.size());
        } else {
            log.info("   Benefits already present - skipped creation.");
        }

        return result;
    }

    private Benefit createBenefitIfMissing(BenefitType type, String name, String description,
                                           BigDecimal value, String configJson,
                                           List<Benefit> result, List<Benefit> toCreate) {
        return benefitRepository.findByName(name)
                .map(existing -> {
                    result.add(existing);
                    return existing;
                })
                .orElseGet(() -> {
                    Benefit b = Benefit.builder()
                            .type(type)
                            .name(name)
                            .description(description)
                            .value(value)
                            .configJson(configJson)
                            .build();
                    result.add(b);
                    toCreate.add(b);
                    return b;
                });
    }

    private void seedPlansIfMissing() {
        int created = 0;

        if (planRepository.findByType(PlanType.MONTHLY).isEmpty()) {
            planRepository.save(MembershipPlan.builder()
                    .type(PlanType.MONTHLY)
                    .price(new BigDecimal("199.00"))
                    .durationDays(30)
                    .description("Monthly membership with core benefits")
                    .active(true)
                    .build());
            created++;
        }
        if (planRepository.findByType(PlanType.QUARTERLY).isEmpty()) {
            planRepository.save(MembershipPlan.builder()
                    .type(PlanType.QUARTERLY)
                    .price(new BigDecimal("549.00"))
                    .durationDays(90)
                    .description("Quarterly membership - Save ~8%")
                    .active(true)
                    .build());
            created++;
        }
        if (planRepository.findByType(PlanType.YEARLY).isEmpty()) {
            planRepository.save(MembershipPlan.builder()
                    .type(PlanType.YEARLY)
                    .price(new BigDecimal("1999.00"))
                    .durationDays(365)
                    .description("Yearly membership - Best value, Save ~16%")
                    .active(true)
                    .build());
            created++;
        }

        if (created > 0) {
            log.info("   Created {} new plans.", created);
        } else {
            log.info("   Plans already present - skipped creation.");
        }
    }

    private void seedTiersIfMissing(List<Benefit> allBenefits) {
        // Build lookup by name from the (possibly freshly created) benefits
        Benefit freeDelivery = findBenefitByName(allBenefits, "Free Delivery");
        Benefit percent5 = findBenefitByName(allBenefits, "5% Extra Discount");
        Benefit percent10 = findBenefitByName(allBenefits, "10% Extra Discount");
        Benefit percent15 = findBenefitByName(allBenefits, "15% Extra Discount");
        Benefit earlyAccess = findBenefitByName(allBenefits, "Early Access to Sales");
        Benefit prioritySupport = findBenefitByName(allBenefits, "Priority Support");

        int created = 0;

        if (tierRepository.findByName(TierName.SILVER).isEmpty()) {
            tierRepository.save(MembershipTier.builder()
                    .name(TierName.SILVER)
                    .level(1)
                    .minOrders(0)
                    .minSpend(BigDecimal.ZERO)
                    .evaluationPeriodDays(30)
                    .description("Entry level tier with core benefits")
                    .benefits(Set.of(freeDelivery, percent5))
                    .build());
            created++;
        }
        if (tierRepository.findByName(TierName.GOLD).isEmpty()) {
            tierRepository.save(MembershipTier.builder()
                    .name(TierName.GOLD)
                    .level(2)
                    .minOrders(5)
                    .minSpend(new BigDecimal("10000.00"))
                    .evaluationPeriodDays(30)
                    .description("Gold tier with enhanced benefits")
                    .benefits(Set.of(freeDelivery, percent10, earlyAccess, prioritySupport))
                    .build());
            created++;
        }
        if (tierRepository.findByName(TierName.PLATINUM).isEmpty()) {
            tierRepository.save(MembershipTier.builder()
                    .name(TierName.PLATINUM)
                    .level(3)
                    .minOrders(15)
                    .minSpend(new BigDecimal("30000.00"))
                    .evaluationPeriodDays(30)
                    .description("Highest tier with maximum perks")
                    .benefits(Set.of(freeDelivery, percent15, earlyAccess, prioritySupport))
                    .build());
            created++;
        }

        if (created > 0) {
            log.info("Created {} new tiers.", created);
        } else {
            log.info("Tiers already present - skipped creation.");
        }
    }

    private Benefit findBenefitByName(List<Benefit> benefits, String name) {
        return benefits.stream()
                .filter(b -> name.equals(b.getName()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Required benefit not found: " + name));
    }

    private void seedSampleUserIfMissing() {
        String email = "pavanreddy.gpkr@gmail.com";
        if (userRepository.findByEmail(email).isEmpty()) {
            userRepository.save(User.builder()
                    .name("Pavan Reddy")
                    .email(email)
                    .build());
            log.info("   Created sample user.");
        } else {
            log.info("   Sample user already present - skipped creation.");
        }
    }
}