package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.MembershipPlan;

import java.math.BigDecimal;

public record MembershipPlanResponse(Long id, String name, Integer includedHoursPerMonth, BigDecimal overageDiscount,
        Integer maxActiveBookings) {

    public static MembershipPlanResponse from(MembershipPlan plan) {
        return new MembershipPlanResponse(plan.getId(), plan.getName(), plan.getIncludedHoursPerMonth(),
                plan.getOverageDiscount(), plan.getMaxActiveBookings());
    }
}
